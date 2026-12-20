package org.knowledgeroot.app.mcp;

import lombok.RequiredArgsConstructor;
import org.knowledgeroot.app.page.template.PageTemplate;
import org.knowledgeroot.app.page.template.PageTemplateService;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import java.util.List;

import static org.knowledgeroot.app.mcp.McpToolSupport.params;

/**
 * Managing the page templates of a space for assistants (roadmap 1.3, from R65): creating, changing and
 * deleting them is for space administrators, as in the web UI; list_templates in {@link McpTools} reads them.
 */
@Component
@RequiredArgsConstructor
public class McpTemplateTools {
    private final McpToolSupport support;
    private final McpPages access;
    private final PageTemplateService templates;

    public record Deleted(int id, String message) {}

    @McpTool(name = "create_template", generateOutputSchema = false,
            description = "Adds a page template to a space (space administrators only). Content is Markdown by default "
                    + "or HTML with format=\"html\"; scripts and styles are removed. Pages created with "
                    + "create_page(template=…) start from its name, content and labels.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = false, destructiveHint = false, idempotentHint = false, openWorldHint = false))
    public McpModels.Template createTemplate(
            @McpToolParam(description = "Template name, unique in the space (up to 255 characters)", required = true) String name,
            @McpToolParam(description = "Template content in the given format", required = true) String content,
            @McpToolParam(description = "Space id (from list_spaces); defaults to the default space", required = false) Integer space,
            @McpToolParam(description = "Labels new pages get", required = false) List<String> labels,
            @McpToolParam(description = "Content format: markdown (default) or html", required = false) String format) {
        return support.write("create_template", params("name", name, "content", content, "space", space, "labels", labels, "format", format), () -> {
            int spaceId = access.requireSpace(space);
            String contentFormat = McpMarkdown.format(format);
            return model(templates.create(spaceId, name, McpMarkdown.store(content, contentFormat), labels), contentFormat);
        });
    }

    @McpTool(name = "update_template", generateOutputSchema = false,
            description = "Changes a page template (space administrators only). Omitted fields keep their value; labels "
                    + "replaces the whole list. Pages already created from the template stay as they are.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = false, destructiveHint = false, idempotentHint = true, openWorldHint = false))
    public McpModels.Template updateTemplate(
            @McpToolParam(description = "Template id from list_templates", required = true) int id,
            @McpToolParam(description = "New name", required = false) String name,
            @McpToolParam(description = "New content in the given format", required = false) String content,
            @McpToolParam(description = "The complete new list of labels", required = false) List<String> labels,
            @McpToolParam(description = "Content format: markdown (default) or html", required = false) String format) {
        return support.write("update_template", params("id", id, "name", name, "content", content, "labels", labels, "format", format), () -> {
            PageTemplate current = templates.template(id);
            String contentFormat = McpMarkdown.format(format);
            String newContent = content == null ? current.content() : McpMarkdown.store(content, contentFormat);
            return model(templates.update(id, name == null ? current.name() : name, newContent,
                    labels == null ? current.labels() : labels), contentFormat);
        });
    }

    @McpTool(name = "delete_template", generateOutputSchema = false,
            description = "Deletes a page template (space administrators only). Pages created from it stay.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = false, destructiveHint = true, idempotentHint = false, openWorldHint = false))
    public Deleted deleteTemplate(@McpToolParam(description = "Template id from list_templates", required = true) int id) {
        return support.write("delete_template", params("id", id), () -> {
            templates.delete(id);
            return new Deleted(id, "Template deleted.");
        });
    }

    private McpModels.Template model(PageTemplate template, String format) {
        return new McpModels.Template(template.id(), template.name(), access.spaceRef(template.spaceId()), template.labels(), format,
                McpMarkdown.render(template.content(), format), McpModels.time(template.changeDate()));
    }
}
