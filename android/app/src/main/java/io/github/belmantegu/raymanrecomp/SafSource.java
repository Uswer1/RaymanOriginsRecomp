package io.github.belmantegu.raymanrecomp;

import android.content.ContentResolver;
import android.net.Uri;
import android.os.ParcelFileDescriptor;

import java.io.FileInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;

/** {@link SeekableSource} over a Storage Access Framework document (the player's dump). */
public final class SafSource implements SeekableSource {
    private final ParcelFileDescriptor descriptor;
    private final FileInputStream stream;
    private final FileChannel channel;
    private final long size;

    public SafSource(ContentResolver resolver, Uri uri) throws IOException {
        this.descriptor = resolver.openFileDescriptor(uri, "r");
        if (descriptor == null) {
            throw new IOException("cannot open " + uri);
        }
        this.stream = new FileInputStream(descriptor.getFileDescriptor());
        this.channel = stream.getChannel();
        long stat = descriptor.getStatSize();
        this.size = stat >= 0 ? stat : channel.size();
    }

    @Override
    public long size() {
        return size;
    }

    @Override
    public void readFully(long offset, byte[] dst, int dstOffset, int length) throws IOException {
        ByteBuffer buffer = ByteBuffer.wrap(dst, dstOffset, length);
        long at = offset;
        while (buffer.hasRemaining()) {
            int read = channel.read(buffer, at);
            if (read < 0) throw new IOException("unexpected end of " + size + "-byte source at " + at);
            at += read;
        }
    }

    @Override
    public void close() throws IOException {
        try {
            channel.close();
        } finally {
            try {
                stream.close();
            } finally {
                descriptor.close();
            }
        }
    }
}
