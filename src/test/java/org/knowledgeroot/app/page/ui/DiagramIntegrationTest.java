package org.knowledgeroot.app.page.ui;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdmodel.PDPage;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import tools.jackson.databind.JsonNode;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.zip.CRC32;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** draw.io diagrams (roadmap 1.3): stored as PNG attachments with their model, replaced in place, exported like images. */
class DiagramIntegrationTest extends IsolatedApplicationTest {
    private static final tools.jackson.databind.ObjectMapper JSON = new tools.jackson.databind.ObjectMapper();

    /** A real PNG with a tEXt chunk "mxfile", as draw.io's PNG export writes it. */
    static byte[] drawioPng(Color color, String model) throws Exception {
        var image = new BufferedImage(40, 20, BufferedImage.TYPE_INT_RGB);
        var graphics = image.createGraphics();
        graphics.setColor(color);
        graphics.fillRect(0, 0, 40, 20);
        graphics.dispose();
        var out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        byte[] png = out.toByteArray();
        byte[] data = ("mxfile\0" + model).getBytes(StandardCharsets.ISO_8859_1);
        var chunk = ByteBuffer.allocate(12 + data.length);
        chunk.putInt(data.length).put("tEXt".getBytes(StandardCharsets.ISO_8859_1)).put(data);
        var crc = new CRC32();
        crc.update("tEXt".getBytes(StandardCharsets.ISO_8859_1));
        crc.update(data);
        chunk.putInt((int) crc.getValue());
        int iend = png.length - 12;
        var result = new ByteArrayOutputStream();
        result.write(png, 0, iend);
        result.write(chunk.array());
        result.write(png, iend, 12);
        return result.toByteArray();
    }

    private static int pdfImages(byte[] pdf) throws Exception {
        int count = 0;
        try (var document = Loader.loadPDF(pdf)) {
            for (PDPage page : document.getPages()) {
                for (COSName name : page.getResources().getXObjectNames()) if (page.getResources().isImageXObject(name)) count++;
            }
        }
        return count;
    }

    @Test void diagramsAreStoredReplacedInPlaceAndExportedAsImages() throws Exception {
        var editorClient = login(editor);
        byte[] first = drawioPng(Color.RED, "<mxfile><diagram>first</diagram></mxfile>");
        String created = editorClient.perform(post("/api/v1/pages/" + pageId + "/diagrams").param("name", "Flow chart")
                        .contentType("image/png").content(first))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        JsonNode diagram = JSON.readTree(created);
        int id = diagram.get("id").asInt();
        assertEquals("Flow chart.drawio.png", diagram.get("name").asString());
        assertEquals("/ui/file/" + id + "/download/Flow%20chart.drawio.png", diagram.get("url").asString());
        assertEquals("image/png", jdbc.queryForObject("SELECT type FROM file WHERE id=?", String.class, id));
        editorClient.perform(get("/ui/file/" + id + "/download/x")).andExpect(status().isOk()).andExpect(content().bytes(first));
        String firstKey = jdbc.queryForObject("SELECT hash FROM file WHERE id=?", String.class, id);

        // Saving again replaces the content of the same attachment; the old stored object goes.
        byte[] second = drawioPng(Color.BLUE, "<mxfile><diagram>second</diagram></mxfile>");
        editorClient.perform(put("/api/v1/files/" + id + "/diagram").contentType("image/png").content(second))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(id));
        editorClient.perform(get("/ui/file/" + id + "/download/x")).andExpect(content().bytes(second));
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM file WHERE page_id=? AND deleted=FALSE", Integer.class, pageId));
        assertFalse(Files.exists(STORAGE.resolve(firstKey)), "the replaced content is removed from storage");

        // In the page it is an ordinary image: the PDF export embeds it.
        jdbc.update("UPDATE page SET content=? WHERE id=?", "<p><img src=\"" + diagram.get("url").asString() + "\" alt=\"Flow chart\"></p>", pageId);
        byte[] pdf = login(reader).perform(get("/ui/page/" + pageId + "/export?format=pdf")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        assertEquals(1, pdfImages(pdf));
    }

    @Test void onlyEditorsStoreRealDrawioPngsAndOnlyDiagramsAreReplaced() throws Exception {
        byte[] png = drawioPng(Color.GREEN, "<mxfile/>");
        login(reader).perform(post("/api/v1/pages/" + pageId + "/diagrams").contentType("image/png").content(png))
                .andExpect(status().isForbidden());
        var editorClient = login(editor);
        editorClient.perform(post("/api/v1/pages/" + pageId + "/diagrams").contentType("image/png")
                .content("<svg onload=alert(1)>".getBytes(StandardCharsets.UTF_8))).andExpect(status().isBadRequest());
        var plain = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(4, 4, BufferedImage.TYPE_INT_RGB), "png", plain);
        editorClient.perform(post("/api/v1/pages/" + pageId + "/diagrams").contentType("image/png").content(plain.toByteArray()))
                .andExpect(status().isBadRequest());
        editorClient.perform(multipart("/ui/file").file(new MockMultipartFile("file", "notes.txt", "text/plain", new byte[]{1}))
                .param("pageId", String.valueOf(pageId))).andExpect(status().is3xxRedirection());
        int notes = jdbc.queryForObject("SELECT id FROM file WHERE page_id=? AND name='notes.txt'", Integer.class, pageId);
        editorClient.perform(put("/api/v1/files/" + notes + "/diagram").contentType("image/png").content(png))
                .andExpect(status().isBadRequest());
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM file WHERE page_id=? AND name LIKE '%.drawio.png'", Integer.class, pageId));
    }

    @Test void theEditFormNamesTheDrawioEditor() throws Exception {
        login(editor).perform(get("/ui/page/" + pageId + "/edit")).andExpect(status().isOk())
                .andExpect(content().string(containsString("data-drawio=\"https://embed.diagrams.net\"")))
                .andExpect(content().string(containsString("data-page-id=\"" + pageId + "\"")));
    }
}
