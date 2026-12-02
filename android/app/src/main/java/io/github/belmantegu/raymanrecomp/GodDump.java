package io.github.belmantegu.raymanrecomp;

import java.io.IOException;
import java.util.List;

/**
 * A Games on Demand (SVOD) dump as one virtual read-only disc.
 *
 * <p>The dump is a 45 KB header plus {@code DataNNNN} fragments of 0xA290000 bytes.
 * Each fragment holds 0x14388 data blocks of 0x800 bytes, with a Level 0 hash
 * table before every 0x198 blocks and a Level 1 table before every 0xA1C4 of
 * those. ISO sector N is data block N.
 */
public final class GodDump implements SeekableSource {
    public static final int BLOCK = 0x800;
    private static final long BLOCKS_PER_L0 = 0x198;
    private static final long HASHES_PER_L1 = 0xA1C4;
    private static final long BLOCKS_PER_FILE = 0x14388;

    private final SeekableSource[] fragments;
    private final long[] fragmentSizes;
    private final long total;

    public GodDump(List<SeekableSource> fragments) throws IOException {
        this.fragments = fragments.toArray(new SeekableSource[0]);
        this.fragmentSizes = new long[this.fragments.length];
        long sum = 0;
        for (int i = 0; i < this.fragments.length; ++i) {
            fragmentSizes[i] = this.fragments[i].size();
            sum += fragmentSizes[i];
        }
        this.total = sum;
    }

    @Override
    public long size() {
        return total;
    }

    /** Data block -> {fragment index, byte offset inside that fragment}. */
    static long[] blockToOffset(long block) {
        long fragment = block / BLOCKS_PER_FILE;
        long inFile = block % BLOCKS_PER_FILE;
        long l0 = inFile / BLOCKS_PER_L0 + 1;
        long l1 = l0 / HASHES_PER_L1 + 1;
        return new long[] {fragment, inFile * BLOCK + l0 * 0x1000 + l1 * 0x1000};
    }

    /** Reads one 0x800-byte data block. */
    public void readBlock(long block, byte[] dst, int dstOffset) throws IOException {
        long[] at = blockToOffset(block);
        if (at[0] < 0 || at[0] >= fragments.length) {
            throw new IOException("block " + block + " outside the dump");
        }
        fragments[(int) at[0]].readFully(at[1], dst, dstOffset, BLOCK);
    }

    /**
     * Reads {@code length} bytes starting at data block {@code firstBlock}. Blocks
     * are contiguous inside a fragment except across hash tables, so consecutive
     * blocks are coalesced into one read when possible.
     */
    public void readBlocks(long firstBlock, long length, byte[] dst, int dstOffset) throws IOException {
        long block = firstBlock;
        long remaining = length;
        int out = dstOffset;
        byte[] one = new byte[BLOCK];
        while (remaining > 0) {
            long[] at = blockToOffset(block);
            int fragment = (int) at[0];
            long offset = at[1];
            // How many whole blocks stay contiguous in this fragment?
            long run = 0;
            long budget = fragmentSizes[fragment] - offset;
            while (run < budget / BLOCK && remaining - run * BLOCK > 0) {
                long[] next = blockToOffset(block + run + 1);
                if (next[0] != fragment || next[1] != offset + (run + 1) * BLOCK) break;
                ++run;
                if (run >= 4096) break; // keep the scratch buffer bounded (8 MB)
            }
            long runBytes = Math.min(budget, run * BLOCK);
            int take = (int) Math.min(runBytes, remaining);
            if (take <= 0) {
                readBlock(block, one, 0);
                int n = (int) Math.min(BLOCK, remaining);
                System.arraycopy(one, 0, dst, out, n);
                out += n;
                remaining -= n;
                ++block;
                continue;
            }
            long[] first = blockToOffset(block);
            int fragment0 = (int) first[0];
            long offset0 = first[1];
            fragments[fragment0].readFully(offset0, dst, out, take);
            out += take;
            remaining -= take;
            block += take / BLOCK;
        }
    }

    /** Reads bytes at an arbitrary byte offset of the virtual disc. */
    public void readAt(long offset, byte[] dst, int dstOffset, int length) throws IOException {
        int skip = (int) (offset % BLOCK);
        long block = offset / BLOCK;
        if (skip == 0) {
            readBlocks(block, length, dst, dstOffset);
            return;
        }
        byte[] one = new byte[BLOCK];
        int remaining = length;
        int out = dstOffset;
        readBlock(block, one, 0);
        int take = Math.min(BLOCK - skip, remaining);
        System.arraycopy(one, skip, dst, out, take);
        out += take;
        remaining -= take;
        ++block;
        if (remaining > 0) {
            readBlocks(block, remaining, dst, out);
        }
    }

    @Override
    public void readFully(long offset, byte[] dst, int dstOffset, int length) throws IOException {
        readAt(offset, dst, dstOffset, length);
    }

    @Override
    public void close() throws IOException {
        for (SeekableSource fragment : fragments) fragment.close();
    }
}
