package org.knowledgeroot.app.api;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.knowledgeroot.app.transfer.TreeExportService;
import org.knowledgeroot.app.transfer.TreeImportService;
import org.knowledgeroot.app.util.RequestValidation;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;

/**
 * Export of a space or a page tree as a ZIP archive and the import of such an archive or of a Markdown or HTML
 * file (R67). The import takes the file as raw request body; {@code name} gives its file name and type.
 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
class TransferApiController {
    private final TreeExportService exports;
    private final TreeImportService imports;

    @GetMapping("/spaces/{id}/export")
    void exportSpace(@PathVariable int id, HttpServletResponse response) throws IOException {
        exports.space(id).send(response);
    }

    @GetMapping("/pages/{id}/export-tree")
    void exportTree(@PathVariable int id, HttpServletResponse response) throws IOException {
        RequestValidation.id(id);
        exports.tree(id).send(response);
    }

    @PostMapping("/import")
    @ResponseStatus(HttpStatus.CREATED)
    TreeImportService.ImportResult importFile(@RequestParam String name, @RequestParam(required = false) Integer parent,
                                              @RequestParam(required = false) Integer space,
                                              HttpServletRequest request) throws IOException {
        return imports.importFile(name, request.getInputStream(), parent, space);
    }
}
