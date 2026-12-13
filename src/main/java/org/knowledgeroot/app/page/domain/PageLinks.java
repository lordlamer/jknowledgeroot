package org.knowledgeroot.app.page.domain;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;

import java.net.URI;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Internal links between pages (roadmap 1.3, page linking): {@code /ui/page/{id}}, optionally with a query or an
 * anchor, as the editor's page suggestions write them, and the same address on this installation's public URL
 * ({@code KR_PUBLIC_URL}), as "Copy link" produces it.
 */
public final class PageLinks {
    private static final Pattern PATH = Pattern.compile("^/ui/page/(\\d{1,10})/?(?:[?#].*)?$");

    private PageLinks() {}

    /** The page a link points to, or null when it is no internal page link. */
    public static Integer target(String href, String publicUrl) {
        if (href == null) return null;
        String value = href.trim();
        String origin = origin(publicUrl);
        if (origin != null && value.toLowerCase(Locale.ROOT).startsWith(origin + "/")) value = value.substring(origin.length());
        Matcher matcher = PATH.matcher(value);
        if (!matcher.matches()) return null;
        long id = Long.parseLong(matcher.group(1));
        return id > 0 && id <= Integer.MAX_VALUE ? (int) id : null;
    }

    /** All pages the links of some HTML point to, in order of appearance. */
    public static Set<Integer> targets(String html, String publicUrl) {
        Set<Integer> targets = new LinkedHashSet<>();
        if (html == null || html.isBlank()) return targets;
        for (Element link : Jsoup.parseBodyFragment(html).body().select("a[href]")) {
            Integer target = target(link.attr("href"), publicUrl);
            if (target != null) targets.add(target);
        }
        return targets;
    }

    /** Scheme, host and port of the public URL in lower case, without a trailing slash; null when unset or invalid. */
    static String origin(String publicUrl) {
        if (publicUrl == null || publicUrl.isBlank()) return null;
        try {
            URI uri = URI.create(publicUrl.trim());
            if (uri.getScheme() == null || uri.getHost() == null) return null;
            return (uri.getScheme() + "://" + uri.getHost() + (uri.getPort() >= 0 ? ":" + uri.getPort() : "")).toLowerCase(Locale.ROOT);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
