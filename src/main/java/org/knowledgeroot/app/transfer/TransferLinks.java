package org.knowledgeroot.app.transfer;

import org.jsoup.nodes.Element;
import org.springframework.web.util.UriUtils;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.function.UnaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Rewrites the links of a page (R67): on export, links to exported pages and attachments become relative archive
 * paths; on import, those relative paths become the links of the new pages and attachments. Everything else
 * (external addresses, pages outside the export) stays as it is.
 */
final class TransferLinks {
    /** Attachment addresses of this installation, as the editor, the page view and the client API write them. */
    private static final Pattern ATTACHMENT = Pattern.compile("^/(?:ui/file/(\\d{1,10})/download/[^?#]*|api/v1/files/(\\d{1,10})/content)(?:[?#].*)?$");
    private static final Pattern PAGE = Pattern.compile("^/ui/page/(\\d{1,10})/?(?:\\?[^#]*)?(#.*)?$");
    private static final Pattern SCHEME = Pattern.compile("^[A-Za-z][A-Za-z0-9+.-]*:");

    record ImportedFile(int id, String name) {}

    private TransferLinks() {}

    /** Export: {@code pages} maps exported page ids to true, {@code files} attachment ids to their archive path. */
    static void export(Element body, int pageId, java.util.Set<Integer> pages, Map<Integer, String> files) {
        rewrite(body, value -> {
            Matcher attachment = ATTACHMENT.matcher(value);
            if (attachment.matches()) {
                int id = Integer.parseInt(attachment.group(1) != null ? attachment.group(1) : attachment.group(2));
                String path = files.get(id);
                return path == null ? null : TransferPaths.relative(pageId, path);
            }
            Matcher page = PAGE.matcher(value);
            if (page.matches()) {
                int id = Integer.parseInt(page.group(1));
                if (!pages.contains(id)) return null;
                return TransferPaths.relative(pageId, TransferPaths.html(id)) + (page.group(2) == null ? "" : page.group(2));
            }
            return null;
        });
    }

    /**
     * Import: relative links are resolved against {@code dir} (the folder of the page's HTML file in the archive)
     * and replaced when they name an imported page or attachment.
     */
    static void importLinks(Element body, String dir, Map<String, Integer> pages, Map<String, ImportedFile> files) {
        rewrite(body, value -> {
            if (value.startsWith("/") || value.startsWith("#") || SCHEME.matcher(value).find()) return null;
            int hash = value.indexOf('#');
            String fragment = hash < 0 ? "" : value.substring(hash);
            String path = hash < 0 ? value : value.substring(0, hash);
            int query = path.indexOf('?');
            if (query >= 0) path = path.substring(0, query);
            String resolved = TransferPaths.normalize(dir + UriUtils.decode(path, StandardCharsets.UTF_8));
            if (resolved == null) return null;
            Integer page = pages.get(resolved);
            if (page != null) return "/ui/page/" + page + fragment;
            ImportedFile file = files.get(resolved);
            if (file != null) return "/ui/file/" + file.id() + "/download/" + UriUtils.encodePathSegment(file.name(), StandardCharsets.UTF_8);
            return null;
        });
    }

    /** Applies {@code change} to every src and href; a null result keeps the value. */
    private static void rewrite(Element body, UnaryOperator<String> change) {
        for (Element element : body.select("[src], [href]")) {
            for (String attribute : new String[]{"src", "href"}) {
                if (!element.hasAttr(attribute)) continue;
                String replaced = change.apply(element.attr(attribute).trim());
                if (replaced != null) element.attr(attribute, replaced);
            }
        }
    }
}
