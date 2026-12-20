package org.knowledgeroot.app.page.db;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Thins out old page versions (roadmap 1.3). Versions younger than {@code KR_HISTORY_KEEP_ALL} (30 days) all stay;
 * older ones are reduced to the last version of each day, and beyond {@code KR_HISTORY_KEEP_DAILY} (365 days) to the
 * last version of each week. Always kept: the newest version of a page, every version that changed the title (the
 * former titles let link texts follow a renamed page), and all versions of deleted pages, which the trash removes.
 * {@code KR_HISTORY_KEEP_ALL=0} switches thinning off. The job runs every six hours and is safe to run on several
 * instances at once: each page is thinned in its own transaction and the rule gives the same result twice.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PageHistoryThinning {
    static final int PAGE_BATCH = 200;

    private final JdbcClient jdbc;
    private final org.knowledgeroot.app.cluster.ClusterLease leases;
    private final TransactionTemplate transactions;

    @Value("${knowledgeroot.history.keep-all:30d}")
    private Duration keepAll;
    @Value("${knowledgeroot.history.keep-daily:365d}")
    private Duration keepDaily;

    /** One stored version: history id, title and the time the version was current until. */
    record Version(int id, String name, LocalDateTime changedAt) {}

    @Scheduled(initialDelayString = "PT10M", fixedDelayString = "PT6H")
    public void thinScheduled() {
        if (!leases.leads("history-thinning", java.time.Duration.parse("PT6H"))) return;
        try {
            int removed = thin(LocalDateTime.now());
            if (removed > 0) log.info("Thinned out {} old page versions.", removed);
        } catch (RuntimeException ex) {
            log.warn("Thinning out old page versions failed; it is retried in six hours.", ex);
        }
    }

    /** Thins every page that has versions older than the keep-all period; returns the number of removed versions. */
    public int thin(LocalDateTime now) {
        if (keepAll == null || keepAll.isZero() || keepAll.isNegative()) return 0;
        LocalDateTime allFrom = now.minus(keepAll);
        LocalDateTime dailyFrom = now.minus(keepDaily == null || keepDaily.compareTo(keepAll) < 0 ? keepAll : keepDaily);
        int removed = 0, after = 0;
        List<Integer> pages;
        do {
            // Pages with something to consider: more than one version, at least one older than the keep-all period.
            pages = jdbc.sql("""
                            SELECT h.page_id FROM page_history h JOIN page p ON p.id = h.page_id
                            WHERE p.deleted = 0 AND h.page_id > :after
                            GROUP BY h.page_id HAVING COUNT(*) > 1 AND MIN(h.change_date) < :cutoff
                            ORDER BY h.page_id LIMIT :limit""")
                    .param("after", after).param("cutoff", allFrom).param("limit", PAGE_BATCH)
                    .query(Integer.class).list();
            for (int page : pages) {
                Integer count = transactions.execute(status -> thinPage(page, allFrom, dailyFrom));
                removed += count == null ? 0 : count;
                after = page;
            }
        } while (pages.size() == PAGE_BATCH);
        return removed;
    }

    private int thinPage(int page, LocalDateTime allFrom, LocalDateTime dailyFrom) {
        // Lock the page row: an edit at the same time waits, and a page deleted meanwhile is left to the trash.
        Boolean deleted = jdbc.sql("SELECT deleted FROM page WHERE id = ? FOR UPDATE").param(page).query(Boolean.class).optional().orElse(true);
        if (deleted) return 0;
        List<Version> versions = jdbc.sql("SELECT id, name, change_date FROM page_history WHERE page_id = ? ORDER BY id")
                .param(page).query((rs, row) -> new Version(rs.getInt("id"), rs.getString("name"),
                        rs.getTimestamp("change_date").toLocalDateTime())).list();
        Set<Integer> drop = toDelete(versions, allFrom, dailyFrom);
        if (drop.isEmpty()) return 0;
        // page_history_label rows go with their version (ON DELETE CASCADE).
        return jdbc.sql("DELETE FROM page_history WHERE page_id = :page AND id IN (:ids)")
                .param("page", page).param("ids", drop).update();
    }

    /**
     * The versions of one page (oldest first) that the rule removes. Within a day (or, before {@code dailyFrom},
     * an ISO week) the newest version stays; versions from {@code allFrom} on, title changes and the newest version
     * of the page always stay.
     */
    static Set<Integer> toDelete(List<Version> versions, LocalDateTime allFrom, LocalDateTime dailyFrom) {
        if (versions.size() < 2) return Set.of();
        Set<Integer> keep = new HashSet<>();
        keep.add(versions.get(versions.size() - 1).id());
        Map<String, Integer> lastInPeriod = new HashMap<>();
        String previousName = null;
        for (int i = 0; i < versions.size(); i++) {
            Version version = versions.get(i);
            if (i == 0 || !Objects.equals(version.name(), previousName)) keep.add(version.id());
            previousName = version.name();
            if (!version.changedAt().isBefore(allFrom)) {
                keep.add(version.id());
                continue;
            }
            LocalDate day = version.changedAt().toLocalDate();
            String period = version.changedAt().isBefore(dailyFrom)
                    ? "week " + day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)) : "day " + day;
            // Versions come oldest first, so the last one seen in a period is its newest.
            lastInPeriod.merge(period, version.id(), Math::max);
        }
        keep.addAll(lastInPeriod.values());
        List<Integer> drop = new ArrayList<>();
        for (Version version : versions) if (!keep.contains(version.id())) drop.add(version.id());
        return new HashSet<>(drop);
    }
}
