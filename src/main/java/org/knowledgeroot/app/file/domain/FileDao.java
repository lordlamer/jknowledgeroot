package org.knowledgeroot.app.file.domain;

import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.List;

public interface FileDao {
    List<File> listFiles(FileFilter fileFilter);

    File findById(long id);

    /** Stores the upload and its metadata; returns the id of the new file row. */
    int createFile(MultipartFile file, Integer parentContent, Integer actor);

    void deleteFileById(long id);

    void deleteAllFiles();

    InputStream loadFile(Integer fileId);

    /**
     * Replaces the content of an attachment, keeping its id and name (draw.io diagrams, roadmap 1.3); returns the
     * storage key of the previous content.
     */
    String replaceContent(int fileId, MultipartFile file, Integer actor);

    /** Storage keys of all attachments of the pages, deleted ones included (trash purge). */
    java.util.Set<String> storageKeysOfPages(java.util.Collection<Integer> pageIds);

    /** Removes stored objects no attachment row refers to any more; shared content stays (trash purge). */
    void deleteUnreferencedObjects(java.util.Collection<String> keys);
}
