package org.knowledgeroot.app.api;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.knowledgeroot.app.diagram.DiagramService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;

/**
 * draw.io diagrams (roadmap 1.3): the PNG with its embedded model as raw request body ({@code image/png}). The
 * editor in the browser uses these after saving in draw.io; clients may as well.
 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
class DiagramApiController {
    private final DiagramService diagrams;

    @PostMapping("/pages/{id}/diagrams")
    @ResponseStatus(HttpStatus.CREATED)
    DiagramService.Diagram create(@PathVariable int id, @RequestParam(required = false) String name,
                                  HttpServletRequest request) throws IOException {
        return diagrams.create(id, name, request.getInputStream());
    }

    @PutMapping("/files/{fileId}/diagram")
    DiagramService.Diagram replace(@PathVariable int fileId, HttpServletRequest request) throws IOException {
        return diagrams.replace(fileId, request.getInputStream());
    }
}
