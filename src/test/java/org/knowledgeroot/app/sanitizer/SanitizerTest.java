package org.knowledgeroot.app.sanitizer;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class SanitizerTest {

    @ParameterizedTest
    @ValueSource(strings = {
            "<noscript><style></noscript><script>alert(1)</script>",
            "<img src=x onerror=alert(1)>",
            "<svg><a xlink:href='javascript:alert(1)'>click</a></svg>",
            "<a href='jav&#x61;script:alert(1)'>click</a>",
            "<iframe srcdoc='<script>alert(1)</script>'></iframe>",
            "<p style='background-image:url(javascript:alert(1))'>text</p>",
            "<math><mtext><img src=x onerror=alert(1)></mtext></math>",
            "<img src='data:text/html,<script>alert(1)</script>'>"
    })
    void rejectsExecutableMarkup(String input) {
        String output = Sanitizer.sanitize(input).toLowerCase(java.util.Locale.ROOT);
        for (String dangerous : new String[]{"<script", "<style", "<noscript", "<svg", "<iframe", "<math", "onerror", "javascript:", "data:text/html"}) {
            assertFalse(output.contains(dangerous), output);
        }
    }

    @Test
    void preservesExistingRichTextTablesImagesAndSafeStyles() {
        String output = Sanitizer.sanitize("<h2>Title</h2><p><strong>Bold</strong> <em>italic</em></p>"
                + "<ul><li>Item</li></ul><table><tbody><tr><td>Cell</td></tr></tbody></table>"
                + "<img src='/ui/file/1/download' alt='Picture'>"
                + "<a href='https://example.org'>Link</a><p style='text-align:center;color:red'>Color</p>");
        for (String preserved : new String[]{"<h2>Title</h2>", "<strong>Bold</strong>", "<em>italic</em>",
                "<li>Item</li>", "<td>Cell</td>", "/ui/file/1/download", "https://example.org", "text-align:center", "color:red"}) {
            assertTrue(output.contains(preserved), output);
        }
    }

    @Test
    void preservesEditorCodeBlocksAndDividers() {
        String output = Sanitizer.sanitize("<pre><code>ssh dev@host</code></pre><hr /><pre onclick='x()'>a</pre>");
        assertTrue(output.contains("<pre><code>ssh dev&#64;host</code></pre>"), output);
        assertTrue(output.contains("<hr />"), output);
        assertTrue(!output.contains("onclick"), output);
    }

    @Test
    void keepsTheLanguageOfCodeBlocksOnly() {
        String output = Sanitizer.sanitize("<pre><code class=\"language-mermaid\">flowchart LR\n  A --&gt; B</code></pre>"
                + "<code class=\"evil language-js\">x</code><code class=\"language-a b\">y</code><span class=\"language-x\">z</span>");
        assertTrue(output.contains("<pre><code class=\"language-mermaid\">flowchart LR\n  A --&gt; B</code></pre>"), output);
        assertTrue(output.contains("<code>x</code>"), output);
        assertTrue(output.contains("<code>y</code>"), output);
        assertTrue(!output.contains("class=\"language-x\""), output);
    }

    @Test
    void mermaidSurvivesTheMarkdownRoundTrip() {
        String markdown = "```mermaid\nflowchart LR\n  A --> B\n```";
        String stored = Sanitizer.sanitize(org.knowledgeroot.app.mcp.McpMarkdown.toHtml(markdown));
        assertTrue(stored.contains("<code class=\"language-mermaid\">"), stored);
        assertEquals(markdown, org.knowledgeroot.app.mcp.McpMarkdown.toMarkdown(stored));
    }

    @Test
    void keepsMentionsOfUsersOnly() {
        String mention = "<p>Hi <span class=\"kr-mention\" data-mention=\"ada.lovelace\">@ada.lovelace</span></p>";
        // The sanitizer writes "@" as "&#64;", which reads the same.
        assertEquals(mention, Sanitizer.sanitize(mention).replace("&#64;", "@"));
        // Other classes and values that are no login are dropped; the text stays.
        String forged = Sanitizer.sanitize("<span class=\"evil\" data-mention=\"a b\">x</span><span data-mention=\"ok.\">@ok.</span>");
        assertFalse(forged.contains("evil") || forged.contains("data-mention"), forged);
        assertTrue(forged.contains("x") && forged.contains("&#64;ok."), forged);
        assertEquals("Hi @ada.lovelace", org.knowledgeroot.app.mcp.McpMarkdown.toMarkdown(mention));
    }

    @Test
    void sanitize() {
        String input = "<script>alert('hello')</script>test";
        String expected = "test";
        String actual = Sanitizer.sanitize(input);
        assertEquals(expected, actual, "Sanitizer should remove script tags");
    }
}
