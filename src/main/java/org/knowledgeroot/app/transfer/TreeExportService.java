package org.knowledgeroot.app.transfer;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.Entities;
import org.knowledgeroot.app.file.domain.File;
import org.knowledgeroot.app.file.domain.FileDao;
import org.knowledgeroot.app.file.domain.FileFilter;
import org.knowledgeroot.app.file.domain.StorageException;
import org.knowledgeroot.app.mcp.McpMarkdown;
import org.knowledgeroot.app.page.domain.Page;
import org.knowledgeroot.app.page.domain.PageDao;
import org.knowledgeroot.app.page.domain.PageDraft;
import org.knowledgeroot.app.page.domain.PageEditingService;
import org.knowledgeroot.app.page.domain.PageId;
import org.knowledgeroot.app.page.domain.PageLabelDao;
import org.knowledgeroot.app.page.domain.PagePermission;
import org.knowledgeroot.app.page.domain.PagePermissionDao;
import org.knowledgeroot.app.security.context.domain.UserContext;
import org.knowledgeroot.app.security.context.domain.UserDetails;
import org.knowledgeroot.app.space.Space;
import org.knowledgeroot.app.space.SpaceService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.info.BuildProperties;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Export of a whole space or of a page with its sub-pages as a ZIP archive (R67), see {@link TransferPaths} for
 * the layout. Only pages the viewer may read are included, and only when every page above them is readable too,
 * as in the page tree. A draft that was never published exports its working copy, like the page view shows it
 * to editors. Page permissions are part of the description only when an administrator exports.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TreeExportService {
    /** Upper bound of the readable pages read for one export; the page limit applies to what is exported. */
    private static final int SCAN_LIMIT = 200_000;

    private final PageDao pages;
    private final PagePermissionDao permissions;
    private final PageLabelDao labels;
    private final PageEditingService editing;
    private final SpaceService spaces;
    private final UserContext users;
    private final FileDao files;
    private final TransferRepository repository;
    private final JsonMapper json;
    private final ObjectProvider<BuildProperties> build;

    @Value("${knowledgeroot.transfer.max-pages:5000}")
    private int maxPages;

    /** A planned export: checked and complete before anything is written to the response. */
    public record TreeExport(String filename, Writer writer) {
        public void write(OutputStream out) throws IOException { writer.write(out); }

        /** Streams the archive as a download; the plan has already checked every permission. */
        public void send(jakarta.servlet.http.HttpServletResponse response) throws IOException {
            response.setContentType("application/zip");
            response.setHeader(org.springframework.http.HttpHeaders.CONTENT_DISPOSITION, org.springframework.http.ContentDisposition
                    .attachment().filename(filename, StandardCharsets.UTF_8).build().toString());
            response.setHeader("X-Content-Type-Options", "nosniff");
            response.setHeader(org.springframework.http.HttpHeaders.CACHE_CONTROL, "private, no-store");
            write(response.getOutputStream());
            response.flushBuffer();
        }
    }

    @FunctionalInterface
    public interface Writer { void write(OutputStream out) throws IOException; }

    /** The whole space as far as the viewer may read it. */
    public TreeExport space(int spaceId) {
        spaces.requireView(spaceId);
        Space space = spaces.space(spaceId);
        Integer viewer = viewer();
        List<Integer> tree = reachable(pages.listReadablePagesOfSpace(spaceId, viewer, SCAN_LIMIT), 0, false);
        var scope = new TransferManifest.Scope("space", space.getKey(), space.getName(), null);
        return plan(scope, tree, viewer, TransferPaths.slug(space.getKey(), "space") + "-export-" + LocalDate.now() + ".zip");
    }

    /** A page with all sub-pages the viewer may read. */
    public TreeExport tree(int pageId) {
        Integer viewer = viewer();
        PageId id = new PageId(pageId);
        if (!permissions.hasUserPermission(id, viewer, PagePermission.PermissionLevel.VIEW)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not have access to this page.");
        }
        Page root;
        try {
            root = pages.findById(id);
        } catch (EmptyResultDataAccessException ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Page not found.");
        }
        Space space = spaces.space(root.getSpaceId());
        List<Integer> tree = reachable(pages.listReadablePagesOfSpace(space.getId(), viewer, SCAN_LIMIT), pageId, true);
        if (tree.isEmpty()) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not have access to this page.");
        var scope = new TransferManifest.Scope("page", space.getKey(), space.getName(), pageId);
        return plan(scope, tree, viewer, TransferPaths.slug(root.getName(), "page") + "-export-" + LocalDate.now() + ".zip");
    }

    /** Page ids below {@code root} (and root itself when {@code includeRoot}) in tree order: parents first, siblings by id. */
    private List<Integer> reachable(List<Page> readable, int root, boolean includeRoot) {
        Map<Integer, List<Integer>> children = new HashMap<>();
        Set<Integer> known = new LinkedHashSet<>();
        for (Page page : readable) {
            known.add(page.getPageId().value());
            children.computeIfAbsent(page.getParent() == null ? 0 : page.getParent(), key -> new ArrayList<>()).add(page.getPageId().value());
        }
        children.values().forEach(list -> list.sort(Comparator.naturalOrder()));
        List<Integer> order = new ArrayList<>();
        Deque<Integer> stack = new ArrayDeque<>();
        if (includeRoot) {
            if (!known.contains(root)) return List.of();
            stack.push(root);
        } else {
            List<Integer> top = children.getOrDefault(root, List.of());
            for (int index = top.size() - 1; index >= 0; index--) stack.push(top.get(index));
        }
        while (!stack.isEmpty()) {
            int id = stack.pop();
            order.add(id);
            if (order.size() > maxPages) {
                throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE,
                        "The export has more than " + maxPages + " pages; export a part of the tree instead.");
            }
            List<Integer> below = children.getOrDefault(id, List.of());
            for (int index = below.size() - 1; index >= 0; index--) stack.push(below.get(index));
        }
        return order;
    }

    private TreeExport plan(TransferManifest.Scope scope, List<Integer> tree, Integer viewer, String filename) {
        boolean admin = users.getUserContext().isAdmin();
        Map<Integer, Integer> parents = new HashMap<>();
        Map<Integer, List<File>> attachments = new LinkedHashMap<>();
        Map<Integer, String> filePaths = new HashMap<>();
        Set<Integer> exported = new LinkedHashSet<>(tree);
        for (int id : tree) {
            List<File> list = new ArrayList<>(files.listFiles(FileFilter.builder().pageId(new PageId(id)).build()));
            list.sort(Comparator.comparing(File::getId));
            attachments.put(id, list);
            for (File file : list) filePaths.put(file.getId(), TransferPaths.file(id, file.getId(), file.getName()));
        }
        return new TreeExport(filename, out -> write(out, scope, tree, exported, parents, attachments, filePaths, viewer, admin));
    }

    private void write(OutputStream out, TransferManifest.Scope scope, List<Integer> tree, Set<Integer> exported,
                       Map<Integer, Integer> parents, Map<Integer, List<File>> attachments, Map<Integer, String> filePaths,
                       Integer viewer, boolean admin) throws IOException {
        ZipOutputStream zip = new ZipOutputStream(out, StandardCharsets.UTF_8);
        List<TransferManifest.PageEntry> entries = new ArrayList<>();
        Map<Integer, String> names = new HashMap<>();
        for (int id : tree) {
            Page page = pages.findById(new PageId(id));
            Integer parent = page.getParent() != null && exported.contains(page.getParent()) ? page.getParent() : null;
            parents.put(id, parent);
            String name = page.getName();
            String content = page.getContent();
            List<String> pageLabels = labels.listForPage(page.getPageId());
            if (!page.isPublished()) {
                PageDraft draft = editing.draft(page.getPageId()).orElse(null);
                if (draft != null) {
                    content = draft.content();
                    if (draft.name() != null && !draft.name().isBlank()) name = draft.name();
                    if (draft.labels() != null) pageLabels = draft.labels();
                }
            }
            if (name == null || name.isBlank()) name = "Page " + id;
            names.put(id, name);
            Element body = Jsoup.parseBodyFragment(content == null ? "" : content).body();
            TransferLinks.export(body, id, exported, filePaths);
            put(zip, TransferPaths.html(id), document(name, body.html()));
            put(zip, TransferPaths.markdown(id), "# " + name + "\n\n" + McpMarkdown.render(body.html(), McpMarkdown.MARKDOWN));
            List<TransferManifest.FileEntry> fileEntries = new ArrayList<>();
            for (File file : attachments.get(id)) {
                String path = filePaths.get(file.getId());
                try (InputStream in = files.loadFile(file.getId())) {
                    zip.putNextEntry(new ZipEntry(path));
                    in.transferTo(zip);
                    zip.closeEntry();
                } catch (StorageException ex) {
                    // A missing stored object must not break the backup of everything else; the manifest leaves it out.
                    log.warn("Export skips attachment {} of page {}: {}", file.getId(), id, ex.getMessage());
                    continue;
                }
                String hash = file.getHash();
                fileEntries.add(new TransferManifest.FileEntry(file.getId(), file.getName(), file.getType(),
                        file.getSize() == null ? 0 : file.getSize(),
                        hash != null && hash.startsWith("sha256-") ? hash.substring(7) : null, path));
            }
            TransferManifest.Permissions grants = admin
                    ? new TransferManifest.Permissions(permissions.isInheriting(page.getPageId()), repository.grants(id))
                    : null;
            entries.add(new TransferManifest.PageEntry(id, parent, name, page.isPublished(), pageLabels,
                    page.getCreatedByLogin(), date(page.getCreateDate()), page.getChangedByLogin(), date(page.getChangeDate()),
                    TransferPaths.html(id), TransferPaths.markdown(id), grants, fileEntries));
        }
        put(zip, TransferPaths.INDEX, index(scope, tree, parents, names));
        BuildProperties properties = build.getIfAvailable();
        var manifest = new TransferManifest(TransferManifest.FORMAT, TransferManifest.VERSION, date(LocalDateTime.now()),
                properties == null ? null : properties.getVersion(), scope, entries);
        put(zip, TransferPaths.MANIFEST, json.writerWithDefaultPrettyPrinter().writeValueAsString(manifest));
        zip.finish();
        zip.flush();
    }

    private static void put(ZipOutputStream zip, String path, String text) throws IOException {
        zip.putNextEntry(new ZipEntry(path));
        zip.write(text.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }

    /** A page as a standalone document; the import takes the content from the {@code article} element. */
    static String document(String title, String content) {
        String escaped = Entities.escape(title);
        return "<!DOCTYPE html>\n<html>\n<head>\n<meta charset=\"utf-8\">\n<title>" + escaped + "</title>\n</head>\n<body>\n<h1>"
                + escaped + "</h1>\n<article class=\"kr-page-content\">\n" + content + "\n</article>\n</body>\n</html>\n";
    }

    private static String index(TransferManifest.Scope scope, List<Integer> tree, Map<Integer, Integer> parents, Map<Integer, String> names) {
        StringBuilder html = new StringBuilder("<!DOCTYPE html>\n<html>\n<head>\n<meta charset=\"utf-8\">\n<title>")
                .append(Entities.escape(scope.spaceName())).append("</title>\n</head>\n<body>\n<h1>")
                .append(Entities.escape(scope.spaceName())).append("</h1>\n");
        // One list in tree order; the depth shows as indentation.
        Map<Integer, Integer> depth = new HashMap<>();
        html.append("<ul style=\"list-style:none;padding-left:0\">\n");
        for (int id : tree) {
            Integer parent = parents.get(id);
            int level = parent == null ? 0 : depth.get(parent) + 1;
            depth.put(id, level);
            html.append("<li style=\"margin-left:").append(level * 1.5).append("em\"><a href=\"").append(TransferPaths.html(id))
                    .append("\">").append(Entities.escape(names.get(id))).append("</a></li>\n");
        }
        return html.append("</ul>\n</body>\n</html>\n").toString();
    }

    private static String date(LocalDateTime value) {
        return value == null ? null : value.truncatedTo(ChronoUnit.SECONDS).toString();
    }

    private Integer viewer() {
        UserDetails user = users.getUserContext();
        if (user.isGuest()) return null;
        try {
            return Integer.valueOf(user.getUserId());
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
