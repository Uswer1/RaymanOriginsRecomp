package io.github.belmantegu.raymanrecomp;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;

/** {@link SeekableSource} over a plain host file (desktop tests, app-internal paths). */
public final class FileSeekableSource implements SeekableSource {
    private final RandomAccessFile file;

    public FileSeekableSource(File path) throws IOException {
        this.file = new RandomAccessFile(path, "r");
    }

    @Override
    public long size() throws IOException {
        return file.length();
    }

    @Override
    public void readFully(long offset, byte[] dst, int dstOffset, int length) throws IOException {
        file.seek(offset);
        file.readFully(dst, dstOffset, length);
    }

    @Override
    public void close() throws IOException {
        file.close();
    }
}
