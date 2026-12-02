package io.github.belmantegu.raymanrecomp;

import java.io.IOException;

/** Random-access read of one game file, wherever it comes from (dump, disk, SAF). */
public interface SourceFile {
    long size() throws IOException;

    /** Reads exactly {@code length} bytes at {@code offset}. */
    void read(long offset, byte[] dst, int dstOffset, int length) throws IOException;
}
