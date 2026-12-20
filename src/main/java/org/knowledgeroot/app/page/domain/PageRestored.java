package org.knowledgeroot.app.page.domain;

/** A page came back from the trash (roadmap 1.3), with {@code subPages} sub-pages deleted together with it. */
public record PageRestored(PageId pageId, Integer actorId, int subPages) {
}
