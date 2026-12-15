package org.knowledgeroot.app.page.domain;

/**
 * A new version of a page became visible to readers (R66): edit, publish, or a page created as published.
 * {@code previousContent} is what readers saw before, or null when the page was not visible yet; users mentioned in
 * the new content but not in the previous one are told (roadmap 1.3).
 */
public record PagePublished(PageId pageId, Integer actorId, String previousContent) {
}
