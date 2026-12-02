package io.github.belmantegu.raymanrecomp;

import java.io.IOException;

/** One file of the dump, read through the disc's block mapping. */
public final class DiscFile implements SourceFile {
    private final GodDump disc;
    private final long firstBlock;
    private final long size;

    public DiscFile(GodDump disc, long firstBlock, long size) {
        this.disc = disc;
        this.firstBlock = firstBlock;
        this.size = size;
    }

    @Override
    public long size() {
        return size;
    }

    @Override
    public void read(long offset, byte[] dst, int dstOffset, int length) throws IOException {
        disc.readAt(firstBlock * GodDump.BLOCK + offset, dst, dstOffset, length);
    }
}
