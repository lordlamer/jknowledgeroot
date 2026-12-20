-- Operation with several instances (roadmap 1.3): leases that let one instance at a time run a
-- background job or hold the live editing session of a page. Times are database time, so the
-- clocks of the instances do not matter.
CREATE TABLE cluster_lease (
    name VARCHAR(191) CHARACTER SET ascii COLLATE ascii_bin NOT NULL PRIMARY KEY,
    holder VARCHAR(191) NOT NULL,
    expires DATETIME(3) NOT NULL
) ENGINE=InnoDB;
