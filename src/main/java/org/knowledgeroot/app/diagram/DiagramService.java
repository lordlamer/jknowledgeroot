package org.knowledgeroot.app.diagram;

import lombok.RequiredArgsConstructor;
import org.knowledgeroot.app.file.domain.BytesUpload;
import org.knowledgeroot.app.file.domain.File;
import org.knowledgeroot.app.file.domain.FileDao;
import org.knowledgeroot.app.file.domain.FileUploadService;
import org.knowledgeroot.app.file.domain.UploadPolicy;
import org.knowledgeroot.app.page.domain.PageId;
import org.knowledgeroot.app.page.domain.PagePermission;
import org.knowledgeroot.app.page.domain.PagePermissionDao;
import org.knowledgeroot.app.security.context.domain.UserContext;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Locale;
import java.util.Set;

/**
 * draw.io diagrams (roadmap 1.3): a diagram is a PNG attachment named {@code *.drawio.png} that carries its
 * draw.io model, so it shows like any image (page view, PDF, Word) and stays editable. Saving an edited diagram
 * replaces the content of the same attachment, so links to it stay valid and the attachment list stays short.
 */
@Service
@RequiredArgsConstructor
public class DiagramService {
    public static final String SUFFIX = ".drawio.png";
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1a, '\n'};
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private final FileDao files;
    private final FileUploadService uploads;
    private final PagePermissionDao permissions;
    private final UserContext users;
    private final UploadPolicy policy;
    private final TransactionTemplate transactions;

    public record Diagram(int id, String name, String url) {}

    /** Adds a new diagram to a page; {@code name} may be empty. */
    public Diagram create(int pageId, String name, InputStream body) {
        org.knowledgeroot.app.util.RequestValidation.id(pageId);
        requireEdit(pageId);
        byte[] bytes = read(body);
        String filename = filename(name);
        int id = uploads.upload(pageId, new BytesUpload(filename, "image/png", bytes)).getFirst();
        return diagram(id, filename);
    }

    /** Replaces the content of an existing diagram. */
    public Diagram replace(int fileId, InputStream body) {
        org.knowledgeroot.app.util.RequestValidation.id(fileId);
        File file;
        try {
            file = files.findById(fileId);
        } catch (EmptyResultDataAccessException ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "File not found.");
        }
        requireEdit(file.getPageId());
        if (file.getName() == null || !file.getName().toLowerCase(Locale.ROOT).endsWith(SUFFIX)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "This attachment is not a diagram.");
        }
        byte[] bytes = read(body);
        var user = users.getUserContext();
        Integer actor = user.isGuest() ? null : Integer.valueOf(user.getUserId());
        String previous = transactions.execute(status ->
                files.replaceContent(fileId, new BytesUpload(file.getName(), "image/png", bytes), actor));
        if (previous != null) files.deleteUnreferencedObjects(Set.of(previous));
        return diagram(fileId, file.getName());
    }

    private void requireEdit(Integer pageId) {
        var user = users.getUserContext();
        Integer actor = user.isGuest() ? null : Integer.valueOf(user.getUserId());
        if (pageId == null || !permissions.hasUserPermission(new PageId(pageId), actor, PagePermission.PermissionLevel.EDIT)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
    }

    /** The PNG with its embedded draw.io model, within the upload limit. */
    private byte[] read(InputStream body) {
        byte[] bytes;
        try {
            bytes = body.readNBytes((int) Math.min(Integer.MAX_VALUE - 8, policy.maxFileBytes() + 1));
        } catch (IOException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The diagram could not be read.");
        }
        if (bytes.length > policy.maxFileBytes()) UploadPolicy.tooLarge();
        if (!isDrawioPng(bytes)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The diagram is not a draw.io PNG.");
        return bytes;
    }

    /** A PNG whose text chunks hold a draw.io model ({@code mxfile}). */
    static boolean isDrawioPng(byte[] bytes) {
        if (bytes.length < PNG.length || !Arrays.equals(Arrays.copyOf(bytes, PNG.length), PNG)) return false;
        return new String(bytes, StandardCharsets.ISO_8859_1).contains("mxfile");
    }

    static String filename(String name) {
        String base = name == null ? "" : name.trim();
        if (base.toLowerCase(Locale.ROOT).endsWith(SUFFIX)) base = base.substring(0, base.length() - SUFFIX.length());
        base = base.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]+", " ").replaceAll("\\s+", " ").trim();
        if (base.length() > 100) base = base.substring(0, 100).trim();
        if (base.isEmpty() || base.startsWith(".")) base = "diagram-" + LocalDateTime.now().format(STAMP);
        return base + SUFFIX;
    }

    private static Diagram diagram(int id, String name) {
        return new Diagram(id, name, "/ui/file/" + id + "/download/"
                + org.springframework.web.util.UriUtils.encodePathSegment(name, StandardCharsets.UTF_8));
    }
}
