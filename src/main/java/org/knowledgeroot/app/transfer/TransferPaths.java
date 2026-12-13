package org.knowledgeroot.app.transfer;

import java.text.Normalizer;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;

/**
 * The stable layout of an export archive (R67):
 * <pre>
 * knowledgeroot-export.json        description of all pages (TransferManifest)
 * index.html                       table of contents
 * pages/{id}/page.html             the page as a standalone HTML document
 * pages/{id}/page.md               the page as Markdown
 * pages/{id}/files/{fileId}-{name} its attachments; the name reduced to letters, digits, '.', '-' and '_'
 * </pre>
 * Links between exported pages and to exported attachments are relative, so the archive can be browsed unpacked.
 */
final class TransferPaths {
    static final String MANIFEST = "knowledgeroot-export.json";
    static final String INDEX = "index.html";
    static final String PAGES = "pages/";
    private static final int MAX_NAME = 100;

    private TransferPaths() {}

    static String pageDir(int pageId) { return PAGES + pageId + "/"; }
    static String html(int pageId) { return pageDir(pageId) + "page.html"; }
    static String markdown(int pageId) { return pageDir(pageId) + "page.md"; }
    static String file(int pageId, int fileId, String name) { return pageDir(pageId) + "files/" + fileId + "-" + slug(name, "file"); }

    /** A name reduced to ASCII letters, digits, '.', '-' and '_', for archive paths and download names. */
    static String slug(String name, String fallback) {
        String plain = name == null ? "" : Normalizer.normalize(name, Normalizer.Form.NFKD).replaceAll("\\p{M}+", "");
        String slug = plain.replaceAll("[^A-Za-z0-9._-]+", "_").replaceAll("_+", "_").replaceAll("^[._]+", "").replaceAll("_+$", "");
        if (slug.length() > MAX_NAME) slug = slug.substring(0, MAX_NAME);
        return slug.isEmpty() ? fallback : slug;
    }

    /** The relative link from a page's HTML file to another archive path. */
    static String relative(int fromPage, String target) {
        String dir = pageDir(fromPage);
        if (target.startsWith(dir)) return target.substring(dir.length());
        return "../" + target.substring(PAGES.length());
    }

    /**
     * An archive path with "." and ".." resolved, or null when it is absolute, leaves the archive, uses backslashes,
     * a drive letter or control characters: such entries are refused (zip slip).
     */
    static String normalize(String path) {
        if (path == null || path.isEmpty() || path.startsWith("/") || path.contains("\\") || path.indexOf(':') >= 0
                || path.chars().anyMatch(c -> c < 0x20 || c == 0x7f)) return null;
        Deque<String> parts = new ArrayDeque<>();
        for (String part : path.split("/", -1)) {
            if (part.isEmpty() || part.equals(".")) continue;
            if (part.equals("..")) {
                if (parts.isEmpty()) return null;
                parts.removeLast();
            } else parts.addLast(part);
        }
        return parts.isEmpty() ? null : String.join("/", parts) + (path.endsWith("/") ? "/" : "");
    }

    /** Lower-cased file extension without the dot, or an empty string. */
    static String extension(String filename) {
        if (filename == null) return "";
        int dot = filename.lastIndexOf('.');
        return dot < 0 ? "" : filename.substring(dot + 1).toLowerCase(Locale.ROOT);
    }
}
