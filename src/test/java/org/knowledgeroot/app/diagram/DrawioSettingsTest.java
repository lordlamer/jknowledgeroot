package org.knowledgeroot.app.diagram;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DrawioSettingsTest {
    @Test void onlyHttpsAddressesOrLocalHttpAreUsed() {
        assertEquals("https://embed.diagrams.net", DrawioSettings.validate("https://embed.diagrams.net/"));
        assertEquals("https://draw.example.org/drawio", DrawioSettings.validate(" https://draw.example.org/drawio "));
        assertEquals("http://localhost:8080", DrawioSettings.validate("http://localhost:8080"));
        assertNull(DrawioSettings.validate(""));
        assertNull(DrawioSettings.validate(null));
        assertNull(DrawioSettings.validate("http://draw.example.org"));
        assertNull(DrawioSettings.validate("javascript:alert(1)"));
        assertNull(DrawioSettings.validate("https://draw.example.org/?x=1"));
        assertNull(DrawioSettings.validate("https://user@draw.example.org"));
        assertFalse(new DrawioSettings("").enabled());
    }

    @Test void diagramNamesEndInDrawioPng() {
        assertEquals("Flow.drawio.png", DiagramService.filename("Flow"));
        assertEquals("Flow.drawio.png", DiagramService.filename("Flow.drawio.png"));
        assertEquals("a b.drawio.png", DiagramService.filename("a/b"));
        assertTrue(DiagramService.filename("").matches("diagram-\\d{8}-\\d{6}\\.drawio\\.png"));
        assertTrue(DiagramService.filename("..").startsWith("diagram-"));
    }
}
