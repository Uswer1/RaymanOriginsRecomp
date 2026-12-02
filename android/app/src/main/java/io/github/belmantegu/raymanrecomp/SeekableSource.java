package io.github.belmantegu.raymanrecomp;

import java.io.Closeable;
import java.io.IOException;

/** Random-access read-only byte source: a file, or a SAF document on Android. */
public interface SeekableSource extends Closeable {
    long size() throws IOException;

    /** Reads exactly {@code length} bytes at {@code offset}. */
    void readFully(long offset, byte[] dst, int dstOffset, int length) throws IOException;
}
