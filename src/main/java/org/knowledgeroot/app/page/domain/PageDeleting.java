package org.knowledgeroot.app.page.domain;

import java.util.List;

/**
 * A page with its sub-pages is about to move to the trash (roadmap 1.3). Published inside the deleting transaction
 * while the pages are still readable, so listeners can check who may read them; their writes roll back with it.
 */
public record PageDeleting(PageId pageId, Integer actorId, List<Integer> subPages) {
}
