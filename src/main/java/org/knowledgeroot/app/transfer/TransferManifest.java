package org.knowledgeroot.app.transfer;

import java.util.List;

/**
 * The description file {@code knowledgeroot-export.json} of an export archive (R67). Page ids, file ids and the
 * parent references are those of the exporting installation; an import only uses them to connect the entries.
 * Pages come in tree order: a parent always before its children, siblings by id. Dates are ISO local date-times.
 */
public record TransferManifest(String format, int version, String exportedAt, String application, Scope scope,
                               List<PageEntry> pages) {

    public static final String FORMAT = "knowledgeroot-export";
    public static final int VERSION = 1;

    /** What was exported: {@code space} (the whole space) or {@code page} (a page with its sub-pages). */
    public record Scope(String type, String spaceKey, String spaceName, Integer root) {}

    /**
     * One page. {@code parent} is null for the top of the export. {@code permissions} is only present when an
     * administrator exported; users are named by login, groups by name.
     */
    public record PageEntry(int id, Integer parent, String name, boolean published, List<String> labels,
                            String createdBy, String created, String changedBy, String changed,
                            String html, String markdown, Permissions permissions, List<FileEntry> files) {}

    public record Permissions(boolean inherit, List<Grant> grants) {}

    /** {@code type} user, group or guest; {@code name} the login or group name (null for guests); {@code level} none, view or edit. */
    public record Grant(String type, String name, String level) {}

    /** An attachment; {@code sha256} is the hex digest when the installation stores one, else null. */
    public record FileEntry(int id, String name, String type, long size, String sha256, String path) {}
}
