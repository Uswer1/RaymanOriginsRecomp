package io.github.belmantegu.raymanrecomp;

import java.io.File;
import java.io.IOException;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;

/**
 * Turns a Games on Demand dump into the compact pack, without unpacking it to
 * disk first: the pack is written as the dump is read. Also reports whether the
 * dump's {@code default.xex} is the build this app's recompiled code supports.
 */
public final class DumpImporter {
    /** default.xex of the retail build this APK was built from. */
    public static final String EXPECTED_XEX =
            "53533ae1e2017cfbd20d954f0c04452bba915697fc5308271b30c9a02c07b8dd";

    public interface Progress {
        void onPhase(String label);

        void onBytes(long done, long total);

        void onFile(String path, int index, int total);
    }

    public static final class Result {
        public long packBytes;
        public int files;
        public long uniqueRuns;
        public String xexSha256;
        public boolean supportedBuild;
    }

    private DumpImporter() {}

    public static Result importTo(GodDump disc, File pack, Progress progress) throws IOException {
        List<String[]> found = new ArrayList<>(); // path, block, size
        new XdvdFs(disc).walk((name, block, size) -> found.add(new String[] {name, Long.toString(block), Long.toString(size)}));
        if (found.isEmpty()) {
            throw new IOException("the dump has no files inside");
        }
        found.sort((left, right) -> left[0].compareTo(right[0])); // deterministic pack bytes
        long totalBytes = 0;
        for (String[] entry : found) totalBytes += Long.parseLong(entry[2]);

        if (progress != null) progress.onPhase("Packing");
        Result result = new Result();
        long[] stats;
        try (RdpkWriter writer = new RdpkWriter(pack)) {
            long written = 0;
            int index = 0;
            for (String[] entry : found) {
                long block = Long.parseLong(entry[1]);
                long size = Long.parseLong(entry[2]);
                writer.add(entry[0], new DiscFile(disc, block, size));
                written += size;
                if (progress != null) {
                    progress.onFile(entry[0], ++index, found.size());
                    progress.onBytes(written, totalBytes);
                }
            }
            stats = writer.finish();
        }
        result.packBytes = stats[0];
        result.files = found.size();
        result.uniqueRuns = stats[1];

        if (progress != null) progress.onPhase("Checking the executable");
        for (String[] entry : found) {
            if (!entry[0].equals("default.xex")) continue;
            MessageDigest sha = newSha256();
            byte[] buffer = new byte[1 << 20];
            SourceFile file = new DiscFile(disc, Long.parseLong(entry[1]), Long.parseLong(entry[2]));
            long size = file.size();
            long done = 0;
            while (done < size) {
                int take = (int) Math.min(buffer.length, size - done);
                file.read(done, buffer, 0, take);
                sha.update(buffer, 0, take);
                done += take;
            }
            result.xexSha256 = hex(sha.digest());
            result.supportedBuild = EXPECTED_XEX.equalsIgnoreCase(result.xexSha256);
        }
        return result;
    }

    private static MessageDigest newSha256() throws IOException {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IOException(e);
        }
    }

    static String hex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) sb.append(String.format("%02x", b));
        return sb.toString();
    }
}
