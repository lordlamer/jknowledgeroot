package org.knowledgeroot.app.page.ui;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Table of contents for the page view: gives the first three heading levels of the stored content anchors and
 * lists them. The anchors are added only to the rendered copy; the stored HTML stays as the editor saved it.
 */
record PageOutline(String html, List<Entry> entries) {
    /** One heading; {@code depth} counts from 0 for the highest level the page uses. */
    record Entry(String id, String text, int depth) {}

    /** Below this many headings a page is short enough to read without one. */
    static final int MIN_ENTRIES = 2;
    private static final String PREFIX = "h-";

    static PageOutline of(String html) {
        if (html == null || html.isBlank()) return new PageOutline(html, List.of());
        Document document = Jsoup.parseBodyFragment(html);
        document.outputSettings().prettyPrint(false);
        List<Element> headings = document.body().select("h1, h2, h3").stream()
                .filter(heading -> !heading.text().isBlank()).toList();
        if (headings.size() < MIN_ENTRIES) return new PageOutline(html, List.of());

        int top = headings.stream().mapToInt(PageOutline::level).min().orElse(1);
        Set<String> used = new HashSet<>();
        List<Entry> entries = new ArrayList<>();
        for (Element heading : headings) {
            String id = unique(PREFIX + slug(heading.text()), used);
            heading.attr("id", id);
            entries.add(new Entry(id, heading.text(), level(heading) - top));
        }
        return new PageOutline(document.body().html(), List.copyOf(entries));
    }

    boolean shown() {
        return !entries.isEmpty();
    }

    private static int level(Element heading) {
        return heading.tagName().charAt(1) - '0';
    }

    static String slug(String text) {
        String plain = Normalizer.normalize(text.replace("ß", "ss"), Normalizer.Form.NFKD).replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("(^-+|-+$)", "");
        if (plain.length() > 60) plain = plain.substring(0, 60).replaceAll("-+$", "");
        return plain.isEmpty() ? "section" : plain;
    }

    private static String unique(String id, Set<String> used) {
        String candidate = id;
        for (int i = 2; !used.add(candidate); i++) candidate = id + "-" + i;
        return candidate;
    }
}
