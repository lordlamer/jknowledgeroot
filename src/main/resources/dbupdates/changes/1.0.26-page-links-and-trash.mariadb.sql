-- Page linking (roadmap 1.3): an index of the internal links between pages for "linked from", kept per
-- page revision (link_revision is the revision the index was built from; a catch-up job indexes pages
-- whose revision differs, e.g. existing pages after this update).
CREATE TABLE page_link (
    source_id INT NOT NULL,
    target_id INT NOT NULL,
    PRIMARY KEY (source_id, target_id),
    INDEX page_link_target (target_id),
    CONSTRAINT page_link_source FOREIGN KEY (source_id) REFERENCES page(id) ON DELETE CASCADE,
    CONSTRAINT page_link_target_page FOREIGN KEY (target_id) REFERENCES page(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_uca1400_ai_ci;

ALTER TABLE page ADD COLUMN link_revision BIGINT NULL;

-- Trash per space: a deletion takes the page with its sub-pages; trash_root names the page whose deletion
-- took a page, deleted_at and deleted_by when and by whom. Pages purge after the retention period.
ALTER TABLE page ADD COLUMN deleted_at DATETIME(3) NULL;
ALTER TABLE page ADD COLUMN deleted_by INT NULL;
ALTER TABLE page ADD COLUMN trash_root INT NULL;
ALTER TABLE page ADD INDEX page_trash (deleted, trash_root, deleted_at);

-- Pages deleted before this update count as deleted now, so the retention period starts with the update
-- and nothing is purged right away.
UPDATE page SET deleted_at = CURRENT_TIMESTAMP(3), trash_root = id WHERE deleted = 1;
