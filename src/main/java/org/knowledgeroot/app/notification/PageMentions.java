package org.knowledgeroot.app.notification;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Mentions in a page's content (roadmap 1.3): the editor stores them as
 * {@code <span class="kr-mention" data-mention="login">@login</span>}. Only these spans count, so an annotation such
 * as {@code @Override} in a code block never reaches a user.
 */
final class PageMentions {
    /** A login a mention can name: letters, digits, dots, underscores and dashes, not ending in a separator. */
    static final Pattern LOGIN = Pattern.compile("[A-Za-z0-9][A-Za-z0-9._-]{0,62}[A-Za-z0-9]");
    private static final Set<String> BLOCKS = Set.of("p", "li", "td", "th", "blockquote", "pre", "h1", "h2", "h3", "h4", "h5", "h6");

    private PageMentions() {
    }

    /** The mentioned logins in lower case, in order, without duplicates and at most {@code limit}. */
    static List<String> logins(String html, int limit) {
        var names = new LinkedHashSet<String>();
        if (html == null || html.isBlank()) return List.of();
        for (Element span : Jsoup.parseBodyFragment(html).select("span[data-mention]")) {
            String login = span.attr("data-mention");
            if (LOGIN.matcher(login).matches()) names.add(login.toLowerCase(Locale.ROOT));
            if (names.size() >= limit) break;
        }
        return new ArrayList<>(names);
    }

    /** The text of the paragraph (or list item, cell, heading) holding the first mention of {@code login}. */
    static String context(String html, String login) {
        if (html == null) return null;
        for (Element span : Jsoup.parseBodyFragment(html).select("span[data-mention]")) {
            if (!span.attr("data-mention").equalsIgnoreCase(login)) continue;
            Element block = span;
            while (block.parent() != null && !BLOCKS.contains(block.normalName()) && !"body".equals(block.parent().normalName())) {
                block = block.parent();
            }
            return block.text();
        }
        return null;
    }
}
