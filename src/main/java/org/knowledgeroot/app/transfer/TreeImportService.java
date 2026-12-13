package org.knowledgeroot.app.transfer;

import lombok.RequiredArgsConstructor;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.knowledgeroot.app.file.domain.BytesUpload;
import org.knowledgeroot.app.file.domain.FileUploadService;
import org.knowledgeroot.app.file.domain.UploadPolicy;
import org.knowledgeroot.app.mcp.McpMarkdown;
import org.knowledgeroot.app.page.api.PageDto;
import org.knowledgeroot.app.page.domain.Page;
import org.knowledgeroot.app.page.domain.PageCreationService;
import org.knowledgeroot.app.page.domain.PageDao;
import org.knowledgeroot.app.page.domain.PageId;
import org.knowledgeroot.app.page.domain.PagePermissionDao;
import org.knowledgeroot.app.sanitizer.Sanitizer;
import org.knowledgeroot.app.security.context.domain.UserContext;
import org.knowledgeroot.app.security.context.domain.UserDetails;
import org.knowledgeroot.app.space.SpaceService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.unit.DataSize;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipException;
import java.util.zip.ZipFile;

/**
 * Import below a page or at the top of a space (R67): an export archive of this or another installation (pages,
 * labels, attachments and, for administrators, permissions by user and group name), or a single Markdown or HTML
 * file as one page. Everything is checked before the first page is created, and the import runs in one
 * transaction: either all pages are created or none. Imported pages do not notify watchers.
 */
@Service
@RequiredArgsConstructor
public class TreeImportService {
    private static final int MAX_MANIFEST_BYTES = 16 * 1024 * 1024;
    private static final int MAX_DOCUMENT_BYTES = 4 * 1024 * 1024;
    private static final int MAX_CONTENT_BYTES = 65_535;
    private static final int MAX_NAME = 255;

    private final PageCreationService creation;
    private final PageDao pages;
    private final PagePermissionDao permissions;
    private final SpaceService spaces;
    private final UserContext users;
    private final FileUploadService uploads;
    private final UploadPolicy policy;
    private final TransferRepository repository;
    private final JsonMapper json;
    private final TransactionTemplate transactions;
    private final org.knowledgeroot.app.page.db.PageLinkIndex links;

    @Value("${knowledgeroot.transfer.max-pages:5000}")
    private int maxPages;
    @Value("${knowledgeroot.transfer.max-import-size:500MB}")
    private DataSize maxImportSize;
    @Value("${knowledgeroot.transfer.max-entries:20000}")
    private int maxEntries;

    /** The outcome: the first created page, the counts and what could not be taken over. */
    public record ImportResult(int pageId, int pages, int files, List<Warning> warnings) {}

    /**
     * Something of the archive that was not taken over: {@code user-missing} and {@code group-missing} (a grant of
     * {@code page} names an unknown {@code name}), {@code permissions-inherit} ({@code page} keeps inheriting because
     * none of its grants could be resolved), {@code permissions-skipped} (not an administrator, no page permissions
     * were applied).
     */
    public record Warning(String code, String page, String name) {}

    private record Target(int parent, Integer spaceId) {}

    /** Checks that the viewer may create pages at the target before the upload is read. */
    public void requireTarget(Integer parent, Integer spaceId) {
        target(parent, spaceId);
    }

    public ImportResult importFile(String filename, InputStream body, Integer parent, Integer spaceId) {
        Target target = target(parent, spaceId);
        String extension = TransferPaths.extension(filename);
        if (!List.of("zip", "md", "markdown", "html", "htm").contains(extension)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only .zip, .md and .html files can be imported.");
        }
        Path temp = spool(body);
        try {
            return switch (extension) {
                case "zip" -> archive(temp, target);
                case "md", "markdown" -> markdown(filename, temp, target);
                default -> html(filename, temp, target);
            };
        } finally {
            try { Files.deleteIfExists(temp); } catch (IOException ignored) { }
        }
    }

    private Target target(Integer parent, Integer spaceId) {
        if (parent != null && parent > 0) {
            Page page;
            try {
                page = pages.findById(new PageId(parent));
            } catch (EmptyResultDataAccessException ex) {
                page = null;
            }
            if (page == null || Boolean.TRUE.equals(page.getDeleted())) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Page not found.");
            creation.requireCanCreate(parent);
            return new Target(parent, null);
        }
        int space = spaceId == null ? spaces.defaultSpace().getId() : spaceId;
        spaces.space(space);
        creation.requireCanCreate(null, space);
        return new Target(0, space);
    }

    /** Copies the upload to a temporary file, refusing it beyond the import limit. */
    private Path spool(InputStream body) {
        try {
            Path temp = Files.createTempFile("knowledgeroot-import-", ".tmp");
            long limit = maxImportSize.toBytes();
            try (OutputStream out = Files.newOutputStream(temp)) {
                byte[] buffer = new byte[64 * 1024];
                long total = 0;
                for (int read; (read = body.read(buffer)) >= 0; ) {
                    total += read;
                    if (total > limit) {
                        throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "The import is larger than " + maxImportSize + ".");
                    }
                    out.write(buffer, 0, read);
                }
            } catch (RuntimeException | IOException ex) {
                Files.deleteIfExists(temp);
                throw ex;
            }
            return temp;
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    // --- single documents --------------------------------------------------------------------------------------

    private ImportResult markdown(String filename, Path temp, Target target) {
        String text = text(temp);
        String name = baseName(filename);
        // A leading "# Title" becomes the page name, as the export writes it.
        var heading = java.util.regex.Pattern.compile("\\A\\s*#[ \\t]+([^\\n]+?)[ \\t#]*(?:\\r?\\n|\\z)").matcher(text);
        if (heading.find()) {
            name = heading.group(1).trim();
            text = text.substring(heading.end());
        }
        return single(name, McpMarkdown.store(text, McpMarkdown.MARKDOWN), target);
    }

    private ImportResult html(String filename, Path temp, Target target) {
        Document document = Jsoup.parse(text(temp));
        String name = document.title().isBlank() ? baseName(filename) : document.title().trim();
        Element content = document.selectFirst("article.kr-page-content");
        if (content == null) {
            content = document.body();
            // The heading the export puts above the content is the page name, not content.
            Element first = content.firstElementChild();
            if (first != null && first.tagName().equals("h1") && first.text().trim().equals(name)) first.remove();
        }
        return single(name, content.html(), target);
    }

    private ImportResult single(String name, String html, Target target) {
        String content = content(name, html);
        Integer id = transactions.execute(status -> create(target, name, content, true, List.of()));
        return new ImportResult(id, 1, 0, List.of());
    }

    private String text(Path temp) {
        try {
            if (Files.size(temp) > MAX_DOCUMENT_BYTES) throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "The document is too large.");
            return Files.readString(temp, StandardCharsets.UTF_8);
        } catch (java.nio.charset.MalformedInputException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The document is not UTF-8 text.");
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    private static String baseName(String filename) {
        String name = filename == null ? "" : filename.replaceAll(".*[/\\\\]", "");
        int dot = name.lastIndexOf('.');
        if (dot > 0) name = name.substring(0, dot);
        return name.isBlank() ? "Imported page" : name.trim();
    }

    // --- export archives ---------------------------------------------------------------------------------------

    private ImportResult archive(Path temp, Target target) {
        try (ZipFile zip = new ZipFile(temp.toFile(), StandardCharsets.UTF_8)) {
            Map<String, ZipEntry> entries = entries(zip);
            ZipEntry manifestEntry = entries.get(TransferPaths.MANIFEST);
            if (manifestEntry == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The archive is not a Knowledgeroot export: " + TransferPaths.MANIFEST + " is missing.");
            }
            TransferManifest manifest = manifest(read(zip, manifestEntry, MAX_MANIFEST_BYTES));
            validate(manifest, entries);
            return transactions.execute(status -> create(zip, entries, manifest, target));
        } catch (ZipException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The file is not a valid ZIP archive.");
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    /** All entries by name; refuses names that leave the archive (zip slip) and archives with too many entries. */
    private Map<String, ZipEntry> entries(ZipFile zip) {
        Map<String, ZipEntry> entries = new HashMap<>();
        Enumeration<? extends ZipEntry> all = zip.entries();
        while (all.hasMoreElements()) {
            ZipEntry entry = all.nextElement();
            if (entries.size() >= maxEntries) throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "The archive has too many entries.");
            String name = entry.getName();
            if (!name.equals(TransferPaths.normalize(name))) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The archive contains an invalid path: " + name);
            }
            if (!entry.isDirectory()) entries.put(name, entry);
        }
        return entries;
    }

    private TransferManifest manifest(byte[] bytes) {
        try {
            return json.rebuild().disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES).build()
                    .readValue(bytes, TransferManifest.class);
        } catch (JacksonException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The description " + TransferPaths.MANIFEST + " cannot be read.");
        }
    }

    private void validate(TransferManifest manifest, Map<String, ZipEntry> entries) {
        if (!TransferManifest.FORMAT.equals(manifest.format())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The archive is not a Knowledgeroot export.");
        }
        if (manifest.version() < 1 || manifest.version() > TransferManifest.VERSION) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The export format version " + manifest.version() + " is not supported.");
        }
        if (manifest.pages() == null || manifest.pages().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The archive contains no pages.");
        }
        if (manifest.pages().size() > maxPages) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "The archive has more than " + maxPages + " pages.");
        }
        Set<Integer> listed = new HashSet<>();
        for (TransferManifest.PageEntry page : manifest.pages()) if (page != null) listed.add(page.id());
        Set<Integer> seen = new HashSet<>();
        for (TransferManifest.PageEntry page : manifest.pages()) {
            if (page == null || !seen.add(page.id())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The description lists a page twice.");
            if (page.html() == null || !entries.containsKey(page.html())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The archive lacks the content of page " + page.id() + ".");
            }
            if (page.parent() != null && listed.contains(page.parent()) && !seen.contains(page.parent())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The description lists page " + page.id() + " before its parent.");
            }
            for (TransferManifest.FileEntry file : page.files() == null ? List.<TransferManifest.FileEntry>of() : page.files()) {
                if (file == null || file.path() == null || !entries.containsKey(file.path())) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The archive lacks an attachment of page " + page.id() + ".");
                }
                if (entries.get(file.path()).getSize() > policy.maxFileBytes()) UploadPolicy.tooLarge();
            }
        }
    }

    private ImportResult create(ZipFile zip, Map<String, ZipEntry> entries, TransferManifest manifest, Target target) {
        boolean admin = users.getUserContext().isAdmin();
        Integer actor = actor();
        Map<Integer, Integer> created = new HashMap<>();
        Map<String, Integer> pagePaths = new HashMap<>();
        Map<String, TransferLinks.ImportedFile> filePaths = new HashMap<>();
        List<Warning> warnings = new ArrayList<>();
        int fileCount = 0;
        Integer first = null;
        for (TransferManifest.PageEntry page : manifest.pages()) {
            Integer parent = page.parent() == null ? null : created.get(page.parent());
            String name = name(page.name(), page.id());
            int id = create(parent == null ? target : new Target(parent, null), name, "", page.published(),
                    page.labels() == null ? List.of() : page.labels());
            if (first == null) first = id;
            created.put(page.id(), id);
            pagePaths.put(page.html(), id);
            for (TransferManifest.FileEntry file : page.files() == null ? List.<TransferManifest.FileEntry>of() : page.files()) {
                String type = file.type() == null || file.type().isBlank() ? "application/octet-stream" : file.type();
                byte[] bytes = read(zip, entries.get(file.path()), policy.maxFileBytes());
                int fileId = uploads.upload(id, new BytesUpload(file.name(), type, bytes)).getFirst();
                filePaths.put(file.path(), new TransferLinks.ImportedFile(fileId, UploadPolicy.name(file.name())));
                fileCount++;
            }
            if (admin && page.permissions() != null && !page.permissions().inherit()) permissions(id, name, page.permissions(), actor, warnings);
        }
        for (TransferManifest.PageEntry page : manifest.pages()) {
            Document document = Jsoup.parse(new String(read(zip, entries.get(page.html()), MAX_DOCUMENT_BYTES), StandardCharsets.UTF_8));
            Element content = document.selectFirst("article.kr-page-content");
            if (content == null) content = document.body();
            String dir = page.html().substring(0, page.html().lastIndexOf('/') + 1);
            TransferLinks.importLinks(content, dir, pagePaths, filePaths);
            String html = content(name(page.name(), page.id()), content.html());
            repository.setImportedContent(created.get(page.id()), html);
            links.index(created.get(page.id()), html);
        }
        if (!admin && manifest.pages().stream().anyMatch(page -> page.permissions() != null && !page.permissions().inherit())) {
            warnings.add(new Warning("permissions-skipped", null, null));
        }
        return new ImportResult(first, manifest.pages().size(), fileCount, List.copyOf(warnings));
    }

    /** Applies exported grants that name existing users and groups; without any, the page keeps inheriting. */
    private void permissions(int pageId, String pageName, TransferManifest.Permissions exported, Integer actor, List<Warning> warnings) {
        List<TransferRepository.ResolvedGrant> resolved = new ArrayList<>();
        for (TransferManifest.Grant grant : exported.grants() == null ? List.<TransferManifest.Grant>of() : exported.grants()) {
            if (grant == null || grant.type() == null || !List.of("none", "view", "edit").contains(grant.level())) continue;
            switch (grant.type()) {
                case "guest" -> resolved.add(new TransferRepository.ResolvedGrant("guest", null, grant.level()));
                case "user" -> repository.userByLogin(String.valueOf(grant.name())).ifPresentOrElse(
                        id -> resolved.add(new TransferRepository.ResolvedGrant("user", id, grant.level())),
                        () -> warnings.add(new Warning("user-missing", pageName, grant.name())));
                case "group" -> repository.groupByName(String.valueOf(grant.name())).ifPresentOrElse(
                        id -> resolved.add(new TransferRepository.ResolvedGrant("group", id, grant.level())),
                        () -> warnings.add(new Warning("group-missing", pageName, grant.name())));
                default -> { }
            }
        }
        if (resolved.isEmpty()) {
            warnings.add(new Warning("permissions-inherit", pageName, null));
            return;
        }
        permissions.setInheriting(new PageId(pageId), false, actor);
        repository.replaceGrants(pageId, resolved, actor);
    }

    private int create(Target target, String name, String content, boolean published, List<String> labels) {
        PageDto dto = new PageDto();
        dto.setParent(target.parent());
        dto.setSpaceId(target.parent() > 0 ? null : target.spaceId());
        dto.setName(name);
        dto.setContent(content);
        dto.setPublished(published);
        List<String> cleaned = labels.stream().filter(label -> label != null && !label.isBlank()).limit(32)
                .map(label -> label.length() > 64 ? label.substring(0, 64) : label).toList();
        return creation.create(dto, cleaned, false);
    }

    /** Sanitised content within the size of a page. */
    private static String content(String pageName, String html) {
        String content = Sanitizer.sanitize(html);
        if (content.getBytes(StandardCharsets.UTF_8).length > MAX_CONTENT_BYTES) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "The content of \"" + pageName + "\" is larger than a page can hold.");
        }
        return content;
    }

    private static String name(String name, int id) {
        String value = name == null || name.isBlank() ? "Page " + id : name.trim();
        return value.length() > MAX_NAME ? value.substring(0, MAX_NAME) : value;
    }

    /** An entry's bytes, refused beyond {@code limit} whatever size the archive claims (zip bombs). */
    private static byte[] read(ZipFile zip, ZipEntry entry, long limit) {
        try (InputStream in = zip.getInputStream(entry)) {
            byte[] bytes = in.readNBytes((int) Math.min(Integer.MAX_VALUE - 8, limit + 1));
            if (bytes.length > limit) throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "An entry of the archive is too large: " + entry.getName());
            return bytes;
        } catch (IOException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The archive cannot be read: " + entry.getName());
        }
    }

    private Integer actor() {
        UserDetails user = users.getUserContext();
        if (user.isGuest()) return null;
        try {
            return Integer.valueOf(user.getUserId());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

}
