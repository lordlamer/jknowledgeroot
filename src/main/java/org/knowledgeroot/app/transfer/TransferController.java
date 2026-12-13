package org.knowledgeroot.app.transfer;

import io.github.wimdeblauwe.htmx.spring.boot.mvc.HtmxRequest;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.knowledgeroot.app.page.domain.Page;
import org.knowledgeroot.app.page.domain.PageDao;
import org.knowledgeroot.app.page.domain.PageId;
import org.knowledgeroot.app.space.SpaceService;
import org.knowledgeroot.app.util.RequestValidation;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.io.IOException;

/** Export of a space or a page tree as a ZIP archive and the import page (R67). */
@Controller
@RequiredArgsConstructor
class TransferController {
    private final TreeExportService exports;
    private final TreeImportService imports;
    private final SpaceService spaces;
    private final PageDao pages;

    @GetMapping("/spaces/{spaceId}/export")
    public void exportSpace(@PathVariable int spaceId, HttpServletResponse response) throws IOException {
        exports.space(spaceId).send(response);
    }

    @GetMapping("/ui/page/{pageId}/export-tree")
    public void exportTree(@PathVariable Integer pageId, HttpServletResponse response) throws IOException {
        RequestValidation.id(pageId);
        exports.tree(pageId).send(response);
    }

    /** The import form for a page (as parent) or the top of a space. */
    @GetMapping("/ui/import")
    String form(@RequestParam(required = false) Integer parent, @RequestParam(required = false) Integer space,
                Model model, HtmxRequest htmx) {
        imports.requireTarget(parent, space);
        if (parent != null && parent > 0) {
            Page page = pages.findById(new PageId(parent));
            model.addAttribute("parentPage", page);
        } else {
            model.addAttribute("space", spaces.space(space == null ? spaces.defaultSpace().getId() : space));
        }
        return htmx.isHtmxRequest() ? "transfer/import :: body" : "transfer/import";
    }

    /** The upload itself: the raw file as request body, so the multipart limits for attachments do not apply. */
    @PostMapping(value = "/ui/import", produces = MediaType.APPLICATION_JSON_VALUE)
    @org.springframework.web.bind.annotation.ResponseBody
    public ResponseEntity<TreeImportService.ImportResult> upload(@RequestParam String name,
                                                                 @RequestParam(required = false) Integer parent,
                                                                 @RequestParam(required = false) Integer space,
                                                                 HttpServletRequest request) throws IOException {
        return ResponseEntity.ok(imports.importFile(name, request.getInputStream(), parent, space));
    }
}
