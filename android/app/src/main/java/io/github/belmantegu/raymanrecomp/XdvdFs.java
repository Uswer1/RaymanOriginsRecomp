package io.github.belmantegu.raymanrecomp;

import java.io.IOException;

/** The Xbox 360 (XDVDFS) directory tree inside a {@link GodDump}. */
public final class XdvdFs {
    /** Sector of the root directory in this dump layout. */
    private static final long ROOT_DIR_BLOCK = 36;
    private static final int MAX_RECORD_NAME = 0x40;

    private final GodDump disc;

    public XdvdFs(GodDump disc) {
        this.disc = disc;
    }

    public interface Visitor {
        /** {@code name} is a slash-separated path; {@code block} and {@code size} locate the data. */
        void file(String name, long block, long size) throws IOException;
    }

    public void walk(Visitor visitor) throws IOException {
        walk("", ROOT_DIR_BLOCK, 0x4000, visitor);
    }

    private void walk(String prefix, long block, long approxSize, Visitor visitor) throws IOException {
        int size = (int) Math.max(0x800, Math.min(approxSize <= 0 ? 0x800 : approxSize, 0x100000));
        byte[] buffer = new byte[size];
        disc.readBlocks(block, size, buffer, 0);
        int at = 0;
        while (at + 14 <= buffer.length) {
            int nameLength = buffer[at + 13] & 0xFF;
            int attributes = buffer[at + 12] & 0xFF;
            if (attributes == 0xFF || nameLength == 0 || nameLength > MAX_RECORD_NAME
                    || at + 14 + nameLength > buffer.length) {
                break;
            }
            long dataBlock = readU32(buffer, at + 4);
            long fileSize = readU32(buffer, at + 8);
            String name = new String(buffer, at + 14, nameLength, java.nio.charset.StandardCharsets.ISO_8859_1);
            String path = prefix.isEmpty() ? name : prefix + "/" + name;
            if ((attributes & 0x10) != 0) {
                walk(path, dataBlock, fileSize, visitor);
            } else {
                visitor.file(path, dataBlock, fileSize);
            }
            at += (14 + nameLength + 3) & ~3;
        }
    }

    private static long readU32(byte[] b, int at) {
        return (b[at] & 0xFFL) | (b[at + 1] & 0xFFL) << 8 | (b[at + 2] & 0xFFL) << 16 | (b[at + 3] & 0xFFL) << 24;
    }
}
