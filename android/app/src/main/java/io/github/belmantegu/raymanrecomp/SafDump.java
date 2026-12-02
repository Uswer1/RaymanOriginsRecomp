package io.github.belmantegu.raymanrecomp;

import android.content.ContentResolver;
import android.database.Cursor;
import android.net.Uri;
import android.provider.DocumentsContract;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Finds the fragments of a Games on Demand dump inside a folder the player
 * picked with the system file dialog: {@code <titleid>/00007000/<hex>.data/DataNNNN}.
 * The player may pick the title folder, the {@code 00007000} folder or the
 * {@code .data} folder itself.
 */
public final class SafDump {
    private static final int MAX_DEPTH = 4;

    private SafDump() {}

    /** True if the picked folder holds a dump; does not open any of its fragments. */
    public static boolean looksLikeDump(ContentResolver resolver, Uri tree) {
        try {
            List<Uri> fragments = new ArrayList<>();
            collect(resolver, tree, DocumentsContract.getTreeDocumentId(tree), 0, fragments);
            return fragments.size() >= 2;
        } catch (Exception e) {
            return false;
        }
    }

    public static GodDump open(ContentResolver resolver, Uri tree) throws IOException {
        List<Uri> fragments = new ArrayList<>();
        String rootId = DocumentsContract.getTreeDocumentId(tree);
        collect(resolver, tree, rootId, 0, fragments);
        if (fragments.size() < 2) {
            throw new IOException("no Xbox 360 dump found in this folder (looked for *.data/DataNNNN)");
        }
        List<SeekableSource> sources = new ArrayList<>();
        try {
            for (Uri fragment : fragments) {
                sources.add(new SafSource(resolver, fragment));
            }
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

    private static void collect(ContentResolver resolver, Uri tree, String documentId, int depth,
                                List<Uri> fragments) throws IOException {
        if (depth > MAX_DEPTH) return;
        List<String[]> children = children(resolver, tree, documentId);
        // The picked folder may itself be the ".data" folder that holds the fragments.
        List<String[]> direct = new ArrayList<>();
        for (String[] child : children) {
            if (!"DIR".equals(child[2]) && child[1].startsWith("Data")) direct.add(child);
        }
        if (direct.size() >= 2) {
            direct.sort((a, b) -> a[1].compareTo(b[1]));
            for (String[] part : direct) {
                fragments.add(DocumentsContract.buildDocumentUriUsingTree(tree, part[0]));
            }
            return;
        }
        // A ".data" folder holds the DataNNNN fragments of one dump.
        for (String[] child : children) {
            if (!"DIR".equals(child[2])) continue;
            if (child[1].endsWith(".data") || child[1].equals("00007000")) {
                List<String[]> data = children(resolver, tree, child[0]);
                List<String[]> parts = new ArrayList<>();
                for (String[] part : data) {
                    if ("DIR".equals(part[2])) continue;
                    if (part[1].startsWith("Data")) parts.add(part);
                }
                if (parts.size() >= 2) {
                    parts.sort((a, b) -> a[1].compareTo(b[1]));
                    for (String[] part : parts) {
                        fragments.add(DocumentsContract.buildDocumentUriUsingTree(tree, part[0]));
                    }
                    return;
                }
                collect(resolver, tree, child[0], depth + 1, fragments);
            }
        }
    }

    /** {documentId, name, "DIR"|"FILE"} for every child of a folder. */
    private static List<String[]> children(ContentResolver resolver, Uri tree, String documentId) {
        Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, documentId);
        String[] columns = {DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                            DocumentsContract.Document.COLUMN_MIME_TYPE};
        List<String[]> out = new ArrayList<>();
        try (Cursor cursor = resolver.query(children, columns, null, null, null)) {
            while (cursor != null && cursor.moveToNext()) {
                String mime = cursor.getString(2);
                boolean dir = DocumentsContract.Document.MIME_TYPE_DIR.equals(mime);
                out.add(new String[] {cursor.getString(0), cursor.getString(1) == null ? "" : cursor.getString(1),
                                      dir ? "DIR" : "FILE"});
            }
        } catch (Exception e) {
            return Collections.emptyList();
        }
        return out;
    }
}
