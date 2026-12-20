package org.knowledgeroot.app.page.db;

import org.junit.jupiter.api.Test;
import org.knowledgeroot.app.page.db.PageHistoryThinning.Version;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The thinning rule for old page versions (roadmap 1.3). */
class PageHistoryThinningTest {
    static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 19, 12, 0);
    static final LocalDateTime ALL_FROM = NOW.minusDays(30);
    static final LocalDateTime DAILY_FROM = NOW.minusDays(365);

    @Test
    void recentVersionsAllStayOlderOnesKeepTheLastOfEachDay() {
        List<Version> versions = new ArrayList<>();
        // Three versions on one day 40 days ago, two on the next day, two within the last 30 days.
        versions.add(new Version(1, "Page", NOW.minusDays(40).withHour(9)));
        versions.add(new Version(2, "Page", NOW.minusDays(40).withHour(10)));
        versions.add(new Version(3, "Page", NOW.minusDays(40).withHour(11)));
        versions.add(new Version(4, "Page", NOW.minusDays(39).withHour(9)));
        versions.add(new Version(5, "Page", NOW.minusDays(39).withHour(17)));
        versions.add(new Version(6, "Page", NOW.minusDays(2).withHour(9)));
        versions.add(new Version(7, "Page", NOW.minusDays(2).withHour(10)));
        // 1 stays as the first title, 3 and 5 as the last of their day, 6 and 7 as recent ones.
        assertEquals(Set.of(2, 4), PageHistoryThinning.toDelete(versions, ALL_FROM, DAILY_FROM));
    }

    @Test
    void beyondAYearOneVersionPerWeekStays() {
        LocalDateTime monday = LocalDateTime.of(2025, 6, 2, 8, 0); // a Monday, more than a year ago
        List<Version> versions = List.of(
                new Version(10, "Page", monday),
                new Version(11, "Page", monday.plusDays(2)),
                new Version(12, "Page", monday.plusDays(6)),
                new Version(13, "Page", monday.plusDays(7)),
                new Version(14, "Page", monday.plusDays(8)));
        // Week one keeps 12 (and 10 as the first title), week two keeps 14, which is also the newest.
        assertEquals(Set.of(11, 13), PageHistoryThinning.toDelete(versions, ALL_FROM, DAILY_FROM));
    }

    @Test
    void titleChangesAndTheNewestVersionAlwaysStay() {
        LocalDateTime day = NOW.minusDays(100);
        List<Version> versions = List.of(
                new Version(20, "Old title", day.withHour(8)),
                new Version(21, "Old title", day.withHour(9)),
                new Version(22, "New title", day.withHour(10)),
                new Version(23, "New title", day.withHour(11)),
                new Version(24, "Old title", day.withHour(12)),
                new Version(25, "Old title", day.withHour(13)));
        // 20, 22 and 24 change the title; 25 is the newest. Only 21 and 23 go.
        assertEquals(Set.of(21, 23), PageHistoryThinning.toDelete(versions, ALL_FROM, DAILY_FROM));
        assertEquals(Set.of(), PageHistoryThinning.toDelete(List.of(new Version(30, "x", day)), ALL_FROM, DAILY_FROM));
    }
}
