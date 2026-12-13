package org.knowledgeroot.app.page.ui;

import io.github.wimdeblauwe.htmx.spring.boot.mvc.HtmxRequest;
import lombok.RequiredArgsConstructor;
import org.knowledgeroot.app.page.domain.PageTrashService;
import org.knowledgeroot.app.space.SpaceService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

/** The trash of a space (roadmap 1.3): list, restore and, for space administrators, empty an entry. */
@Controller
@RequiredArgsConstructor
class PageTrashController {
    private final PageTrashService trash;
    private final SpaceService spaces;

    @GetMapping("/spaces/{spaceId}/trash")
    String list(@PathVariable int spaceId, Model model, HtmxRequest htmx) {
        model.addAttribute("space", spaces.space(spaceId));
        model.addAttribute("items", trash.list(spaceId));
        return htmx.isHtmxRequest() ? "space/trash :: body" : "space/trash";
    }

    @PostMapping("/spaces/{spaceId}/trash/{pageId}/restore")
    String restore(@PathVariable int spaceId, @PathVariable int pageId) {
        trash.restore(pageId);
        return "redirect:/ui/page/" + pageId + "?trigger=reload-sidebar";
    }

    @DeleteMapping("/spaces/{spaceId}/trash/{pageId}")
    String purge(@PathVariable int spaceId, @PathVariable int pageId) {
        trash.purge(pageId);
        return "redirect:/spaces/" + spaceId + "/trash";
    }
}
