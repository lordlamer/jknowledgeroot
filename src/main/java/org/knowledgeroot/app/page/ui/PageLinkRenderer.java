package org.knowledgeroot.app.page.ui;

import lombok.RequiredArgsConstructor;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.knowledgeroot.app.page.db.PageLinkIndex;
import org.knowledgeroot.app.page.domain.PageLinks;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * Internal links on the page view (roadmap 1.3): a link whose text is an earlier name of the page it points to
 * shows the current name, so renaming leaves no stale link text; a link to a page that no longer exists or is in
 * the trash is marked. Only the rendered copy changes; names of pages the viewer may not read are never shown.
 */
@Component
@RequiredArgsConstructor
class PageLinkRenderer {
    static final String MISSING_CLASS = "kr-link-missing";

    private final PageLinkIndex links;
    private final MessageSource messages;

    @Value("${knowledgeroot.notifications.public-url:}")
    private String publicUrl;

    String render(String html, Integer viewer) {
        if (html == null || html.isBlank() || !html.contains("/ui/page/")) return html;
        Document document = Jsoup.parseBodyFragment(html);
        document.outputSettings().prettyPrint(false);
        Map<Element, Integer> targets = new HashMap<>();
        for (Element link : document.body().select("a[href]")) {
            Integer target = PageLinks.target(link.attr("href"), publicUrl);
            if (target != null) targets.put(link, target);
        }
        if (targets.isEmpty()) return html;
        var ids = Set.copyOf(targets.values());
        Map<Integer, String> current = links.readableNames(ids, viewer);
        Map<Integer, Set<String>> former = links.formerNames(current.keySet());
        Set<Integer> missing = links.missing(ids);
        String missingTitle = messages.getMessage("page.show.link-missing", null, "This page no longer exists or is in the trash.",
                LocaleContextHolder.getLocale());
        targets.forEach((link, target) -> {
            if (missing.contains(target)) {
                link.addClass(MISSING_CLASS);
                link.attr("title", missingTitle);
                return;
            }
            String name = current.get(target);
            if (name == null || !link.children().isEmpty()) return;
            String text = link.text().trim();
            if (!text.equals(name) && former.getOrDefault(target, Set.of()).contains(text)) link.text(name);
        });
        return document.body().html();
    }
}
