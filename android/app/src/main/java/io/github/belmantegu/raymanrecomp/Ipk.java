package io.github.belmantegu.raymanrecomp;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * UbiArt IPK (version 3) bundle: header {@code 0x50EC12BA}, then a table of
 * entries, each with its data at {@code base + offset}. Splitting a bundle at
 * entry boundaries is what lets the compact pack deduplicate whole resources.
 */
public final class Ipk {
    private static final int MAGIC = 0x50EC12BA;

    private Ipk() {}

    /** True if {@code header} starts an IPK. */
    public static boolean matches(byte[] header, int length) {
        return length >= 4 && readU32be(header, 0) == MAGIC;
    }

    /**
     * Byte ranges {@code (offset, length)} of every entry's stored data.
     * Returns an empty list for anything that is not a readable IPK v3.
     */
    public static List<long[]> entryRanges(SourceFile file, byte[] headerBuffer) throws IOException {
        List<long[]> ranges = new ArrayList<>();
        long size = file.size();
        if (size < 0x30) return ranges;
        int head = (int) Math.min(size, headerBuffer.length);
        file.read(0, headerBuffer, 0, head);
        if (!matches(headerBuffer, head)) return ranges;
        long base = readU32be(headerBuffer, 12) & 0xFFFFFFFFL;
        if (base <= 0x30 || base > head || base > size) return ranges;
        int p = 0x30;
        while (p + 24 < base) {
            long count = readU32be(headerBuffer, p) & 0xFFFFFFFFL;
            long bytes = readU32be(headerBuffer, p + 4) & 0xFFFFFFFFL;
            long compressed = readU32be(headerBuffer, p + 8) & 0xFFFFFFFFL;
            p += 20; // the three counts + 8-byte timestamp
            if (count <= 0 || p + 8 > base) break;
            long offset = readU64be(headerBuffer, p);
            p += 8 * (int) count;
            if (p + 4 > base) break;
            long nameLength = readU32be(headerBuffer, p) & 0xFFFFFFFFL;
            p += 4 + 2 * (int) nameLength;
            long length = compressed != 0 ? compressed : bytes;
            if (length > 0 && base + offset + length <= size) {
                ranges.add(new long[] {base + offset, length});
            }
            if (p < 0 || p > base) break;
        }
        return ranges;
    }

    private static int readU32be(byte[] b, int at) {
        return (b[at] & 0xFF) << 24 | (b[at + 1] & 0xFF) << 16 | (b[at + 2] & 0xFF) << 8 | (b[at + 3] & 0xFF);
    }

    private static long readU64be(byte[] b, int at) {
        return (readU32be(b, at) & 0xFFFFFFFFL) << 32 | (readU32be(b, at + 4) & 0xFFFFFFFFL);
    }
}
