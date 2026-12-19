package org.knowledgeroot.app.page.ui;

import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.util.HtmlUtils;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A comment as HTML for the page view (roadmap 1.3): the text escaped, with every {@code @login} marked as a mention
 * the way the notification recognises it. Every view gets it as {@code commentText}, used as
 * {@code commentText.html(...)} (Thymeleaf does not let templates call beans directly here).
 */
@ControllerAdvice
public class CommentText {
    @ModelAttribute("commentText")
    public CommentText commentText() {
        return this;
    }

    /** The same mention as {@code NotificationService}: {@code @login} not glued to a word. */
    private static final Pattern MENTION = Pattern.compile("(?<![\\w.@/-])@([A-Za-z0-9][A-Za-z0-9._-]{1,63})");

    public String html(String text) {
        if (text == null) return "";
        String escaped = HtmlUtils.htmlEscape(text);
        Matcher matcher = MENTION.matcher(escaped);
        StringBuilder out = new StringBuilder();
        int last = 0;
        while (matcher.find()) {
            String name = matcher.group(1);
            // A dot, dash or underscore at the end belongs to the sentence, not to the login.
            while (name.endsWith(".") || name.endsWith("-") || name.endsWith("_")) name = name.substring(0, name.length() - 1);
            if (name.length() < 2) continue;
            out.append(escaped, last, matcher.start()).append("<span class=\"kr-mention\">@").append(name).append("</span>");
            last = matcher.start() + 1 + name.length();
        }
        return out.append(escaped.substring(last)).toString();
    }
}
