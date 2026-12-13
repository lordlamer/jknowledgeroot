package org.knowledgeroot.app.page.ui;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PageOutlineTest {

    @Test void headingsGetUniqueAnchorsAndDepthsRelativeToTheHighestLevel() {
        PageOutline outline = PageOutline.of("<p>Intro</p><h2>Erster Start</h2><p>a</p><h3>Größe &amp; Ümläute</h3>"
                + "<h2>Erster Start</h2><h4>not listed</h4>");

        assertEquals(List.of(
                new PageOutline.Entry("h-erster-start", "Erster Start", 0),
                new PageOutline.Entry("h-grosse-umlaute", "Größe & Ümläute", 1),
                new PageOutline.Entry("h-erster-start-2", "Erster Start", 0)), outline.entries());
        assertTrue(outline.html().contains("<h2 id=\"h-erster-start\">Erster Start</h2>"));
        assertTrue(outline.html().contains("<h2 id=\"h-erster-start-2\">"));
        assertTrue(outline.html().contains("<h4>not listed</h4>"));
    }

    @Test void shortPagesKeepTheirHtmlUntouched() {
        String html = "<h2>Only one</h2><pre>  keep\n  spacing</pre>";
        PageOutline outline = PageOutline.of(html);
        assertFalse(outline.shown());
        assertSame(html, outline.html());
        assertFalse(PageOutline.of(null).shown());
        assertFalse(PageOutline.of("<h2> </h2><h3></h3>").shown());
    }

    @Test void rewritingKeepsPreformattedTextAndReplacesForeignIds() {
        PageOutline outline = PageOutline.of("<h1 id=\"content\">A</h1><pre>  x\n    y</pre><h2>!!!</h2>");
        assertTrue(outline.html().contains("<pre>  x\n    y</pre>"));
        assertTrue(outline.html().contains("<h1 id=\"h-a\">"));
        assertEquals("h-section", outline.entries().get(1).id());
    }
}
