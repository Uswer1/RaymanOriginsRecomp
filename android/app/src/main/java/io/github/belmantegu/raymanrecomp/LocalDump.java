package io.github.belmantegu.raymanrecomp;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Opens a dump that is already a readable directory (app storage, or a test path). */
public final class LocalDump {
    private LocalDump() {}

    public static GodDump open(File root) throws IOException {
        List<File> parts = new ArrayList<>();
        collect(root, parts, 0);
        if (parts.size() < 2) {
            throw new IOException("no Xbox 360 dump in " + root + " (looked for *.data/DataNNNN)");
        }
        parts.sort(java.util.Comparator.comparing(File::getPath));
        List<SeekableSource> sources = new ArrayList<>();
        try {
            for (File part : parts) sources.add(new FileSeekableSource(part));
            return new GodDump(sources);
        } catch (IOException e) {
            for (SeekableSource source : sources) {
                try {
                    source.close();
                } catch (IOException ignored) {
                }
            }
            throw e;
        }
    }

    private static void collect(File directory, List<File> out, int depth) {
        if (depth > 4) return;
        File[] children = directory.listFiles();
        if (children == null) return;
        Arrays.sort(children);
        for (File child : children) {
            if (!child.isDirectory()) continue;
            if (child.getName().endsWith(".data") || child.getName().equals("00007000")) {
                File[] data = child.listFiles((dir, name) -> name.startsWith("Data"));
                if (data != null && data.length >= 2) {
                    Arrays.sort(data);
                    out.addAll(Arrays.asList(data));
                    return;
                }
            }
            collect(child, out, depth + 1);
        }
    }
}
