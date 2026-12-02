package io.github.belmantegu.raymanrecomp;

import java.io.Closeable;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Writes a compact game pack ({@code .rdpk}) that {@code PackedDevice} in the
 * runtime reads: every distinct run of bytes is stored once, each file is a list
 * of extents into that store. IPK bundles are split at entry boundaries, so the
 * same resource in twenty bundles costs its space once.
 *
 * <p>Format (little-endian): {@code 'RDPK'}, u32 version 1, u32 file count, u32
 * reserved, u64 table offset, u64 table size, u64 store offset, u64 store size;
 * store: unique runs, 16-byte aligned; table: per file u16 path length, UTF-8
 * path, u64 size, u32 extent count, then u64 file offset, u64 length, u64 pack
 * offset per extent.
 */
public final class RdpkWriter implements Closeable {
    public static final int HEADER_SIZE = 48;
    private static final int ALIGN = 16;
    private static final int CHUNK = 1 << 22;

    public interface Progress {
        void onFile(String path, int index, int total, long storeBytes);
    }

    private final File output;
    private final File temporary;
    private final FileOutputStream store;
    private final Map<String, Long> stored = new HashMap<>();
    private final List<String[]> table = new ArrayList<>(); // path, size, extents-encoded
    private final List<long[]> extents = new ArrayList<>();
    private final byte[] buffer = new byte[CHUNK];
    private long storeBytes;
    private int files;
    private Progress progress;

    public RdpkWriter(File output) throws IOException {
        this.output = output;
        this.temporary = new File(output.getPath() + ".part");
        this.store = new FileOutputStream(temporary);
        store.write(new byte[HEADER_SIZE]);
        storeBytes = HEADER_SIZE;
    }

    public void setProgress(Progress progress) {
        this.progress = progress;
    }

    public void add(String path, SourceFile source) throws IOException {
        long size = source.size();
        List<long[]> runs = runsOf(path, source, size);
        int firstExtent = extents.size();
        for (long[] run : runs) {
            long offset = run[0];
            long length = run[1];
            if (length <= 0) continue;
            // Small runs (nearly all of them: one IPK resource) are read once and
            // hashed in memory, so the player's dump is read once rather than twice.
            String key;
            if (length <= CHUNK) {
                byte[] chunk = new byte[(int) length];
                source.read(offset, chunk, 0, (int) length);
                key = hashOf(chunk, 0, (int) length) + ":" + length;
                Long where = stored.get(key);
                if (where == null) {
                    long align = (ALIGN - (storeBytes % ALIGN)) % ALIGN;
                    if (align > 0) {
                        store.write(new byte[(int) align]);
                        storeBytes += align;
                    }
                    where = storeBytes;
                    store.write(chunk, 0, chunk.length);
                    storeBytes += chunk.length;
                    stored.put(key, where);
                }
                extents.add(new long[] {offset, length, where});
                continue;
            }
            key = hashOf(source, offset, length) + ":" + length;
            Long where = stored.get(key);
            if (where == null) {
                long align = (ALIGN - (storeBytes % ALIGN)) % ALIGN;
                if (align > 0) {
                    store.write(new byte[(int) align]);
                    storeBytes += align;
                }
                where = storeBytes;
                copy(source, offset, length);
                stored.put(key, where);
            }
            extents.add(new long[] {offset, length, where});
        }
        table.add(new String[] {path, Long.toString(size), Integer.toString(extents.size() - firstExtent)});
        ++files;
        if (progress != null) progress.onFile(path, files, files, storeBytes);
    }

    /** Writes the table and the header; returns {pack size, unique runs, store size}. */
    public long[] finish() throws IOException {
        long tableOffset = storeBytes;
        long tableBytes = 0;
        int cursor = 0;
        for (String[] entry : table) {
            byte[] name = entry[0].getBytes(java.nio.charset.StandardCharsets.UTF_8);
            writeU16(name.length);
            store.write(name);
            tableBytes += 2L + name.length;
            writeU64(Long.parseLong(entry[1]));
            tableBytes += 8;
            int count = Integer.parseInt(entry[2]);
            writeU32(count);
            tableBytes += 4;
            for (int i = 0; i < count; ++i) {
                long[] extent = extents.get(cursor++);
                writeU64(extent[0]);
                writeU64(extent[1]);
                writeU64(extent[2]);
                tableBytes += 24;
            }
        }
        long tableSize = tableBytes;
        store.close();
        try (RandomAccessFile file = new RandomAccessFile(temporary, "rw")) {
            file.seek(0);
            file.write(new byte[] {'R', 'D', 'P', 'K'});
            writeU32Raw(file, 1);
            writeU32Raw(file, files);
            writeU32Raw(file, 0);
            writeU64Raw(file, tableOffset);
            writeU64Raw(file, tableSize);
            writeU64Raw(file, HEADER_SIZE);
            writeU64Raw(file, tableOffset - HEADER_SIZE);
        }
        //noinspection ResultOfMethodCallIgnored
        temporary.renameTo(output);
        return new long[] {output.length(), stored.size(), tableOffset - HEADER_SIZE};
    }

    @Override
    public void close() throws IOException {
        try {
            store.close();
        } finally {
            //noinspection ResultOfMethodCallIgnored
            temporary.delete();
        }
    }

    private List<long[]> runsOf(String path, SourceFile source, long size) throws IOException {
        List<long[]> ranges = new ArrayList<>();
        if (path.toLowerCase(java.util.Locale.ROOT).endsWith(".ipk") && size > 0x30) {
            byte[] header = new byte[CHUNK];
            ranges = Ipk.entryRanges(source, header);
        }
        return split(ranges, size);
    }

    /** Entry ranges plus the gaps between them: together they cover the file exactly. */
    private static List<long[]> split(List<long[]> ranges, long size) {
        java.util.TreeMap<Long, Long> sorted = new java.util.TreeMap<>();
        for (long[] range : ranges) sorted.put(range[0], range[1]);
        List<long[]> runs = new ArrayList<>();
        long position = 0;
        for (Map.Entry<Long, Long> entry : sorted.entrySet()) {
            long at = entry.getKey();
            long length = entry.getValue();
            if (at < position) {
                if (at + length <= position) continue;
                length -= position - at;
                at = position;
            }
            if (at > position) runs.add(new long[] {position, at - position});
            runs.add(new long[] {at, length});
            position = at + length;
        }
        if (position < size) runs.add(new long[] {position, size - position});
        return runs;
    }

    private void copy(SourceFile source, long offset, long length) throws IOException {
        long done = 0;
        while (done < length) {
            int take = (int) Math.min(buffer.length, length - done);
            source.read(offset + done, buffer, 0, take);
            store.write(buffer, 0, take);
            storeBytes += take;
            done += take;
        }
    }

    private String hashOf(byte[] data, int offset, int length) throws IOException {
        MessageDigest sha = sha1();
        sha.update(data, offset, length);
        return hex(sha.digest());
    }

    private String hashOf(SourceFile source, long offset, long length) throws IOException {
        MessageDigest sha = sha1();
        long done = 0;
        while (done < length) {
            int take = (int) Math.min(buffer.length, length - done);
            source.read(offset + done, buffer, 0, take);
            sha.update(buffer, 0, take);
            done += take;
        }
        return hex(sha.digest());
    }

    private static MessageDigest sha1() throws IOException {
        try {
            return MessageDigest.getInstance("SHA-1");
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IOException(e);
        }
    }

    private static String hex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) sb.append(String.format("%02x", b));
        return sb.toString();
    }

    private void writeU16(int value) throws IOException {
        store.write(value & 0xFF);
        store.write((value >> 8) & 0xFF);
    }

    private void writeU32(int value) throws IOException {
        for (int i = 0; i < 4; ++i) store.write((value >> (8 * i)) & 0xFF);
        storeBytes += 4;
    }

    private void writeU64(long value) throws IOException {
        for (int i = 0; i < 8; ++i) store.write((int) ((value >> (8 * i)) & 0xFF));
        storeBytes += 8;
    }

    private static void writeU32Raw(RandomAccessFile file, int value) throws IOException {
        for (int i = 0; i < 4; ++i) file.write((value >> (8 * i)) & 0xFF);
    }

    private static void writeU64Raw(RandomAccessFile file, long value) throws IOException {
        for (int i = 0; i < 8; ++i) file.write((int) ((value >> (8 * i)) & 0xFF));
    }
}
