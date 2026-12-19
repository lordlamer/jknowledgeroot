package org.knowledgeroot.app.sanitizer;

import org.owasp.html.HtmlPolicyBuilder;
import org.owasp.html.PolicyFactory;
import org.owasp.html.Sanitizers;

import java.util.regex.Pattern;

/**
 * Sanitizer class to sanitize input
 */
public class Sanitizer {
    /** The language of a code block (class="language-mermaid" and the like), as the editor and Markdown write it. */
    private static final Pattern CODE_LANGUAGE = Pattern.compile("language-[A-Za-z0-9_+#-]{1,40}");
    /** A mention as the editor writes it: <span class="kr-mention" data-mention="login">@login</span>. */
    private static final Pattern MENTION_LOGIN = Pattern.compile("[A-Za-z0-9][A-Za-z0-9._-]{0,62}[A-Za-z0-9]");

    /**
     * Sanitize html input
     *
     * @param input
     * @return cleaned output
     */
    public static String sanitize(String input) {
        /*
        PolicyFactory policy = new HtmlPolicyBuilder()
                .allowElements("a")
                .allowUrlProtocols("https")
                .allowAttributes("href").onElements("a")
                .requireRelNofollowOnLinks()
                .toFactory();
        */

        // create a policy that allows only simple sanitize, links, and images
        PolicyFactory sanitizer = Sanitizers.FORMATTING
                .and(Sanitizers.BLOCKS)
                .and(Sanitizers.IMAGES)
                .and(Sanitizers.LINKS)
                .and(Sanitizers.STYLES)
                .and(Sanitizers.TABLES)
                // Code blocks and dividers offered by the rich-text editor.
                .and(new HtmlPolicyBuilder().allowElements("pre", "hr").toFactory())
                // The language of a code block; "mermaid" is drawn as a diagram in the page view.
                .and(new HtmlPolicyBuilder().allowElements("code")
                        .allowAttributes("class").matching(CODE_LANGUAGE).onElements("code").toFactory())
                // Mentions of users (roadmap 1.3).
                .and(new HtmlPolicyBuilder().allowElements("span")
                        .allowAttributes("data-mention").matching(MENTION_LOGIN).onElements("span")
                        .allowAttributes("class").matching(Pattern.compile("kr-mention")).onElements("span").toFactory())
                ;

        // sanitize input
        return sanitizer.sanitize(input);
    }
}
