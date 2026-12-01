package org.knowledgeroot.app.mcp.oauth;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.util.MultiValueMap;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingRequestWrapper;
import org.springframework.web.util.ContentCachingResponseWrapper;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.List;

/**
 * One log line per OAuth step of an assistant: INFO when it works, WARN with the reason when it
 * does not. Assistants rarely show the server's reason to the user, so the log is where an
 * administrator finds it. Authorization codes, tokens and PKCE verifiers are never logged; only
 * the error fields of failed responses and the client id, name and redirect URIs are read.
 */
@Slf4j
final class McpOAuthLogFilter extends OncePerRequestFilter {
    static final String REGISTER = "/oauth2/register";
    static final String AUTHORIZE = "/oauth2/authorize";
    static final String TOKEN = "/oauth2/token";
    static final String REVOKE = "/oauth2/revoke";
    private static final List<String> PATHS = List.of(REGISTER, AUTHORIZE, TOKEN, REVOKE);
    private static final int BODY_LIMIT = 16 * 1024;
    private static final ObjectMapper JSON = new ObjectMapper();

    private final SecurityContextRepository contexts;

    McpOAuthLogFilter(SecurityContextRepository contexts) {
        this.contexts = contexts;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return "OPTIONS".equals(request.getMethod()) || !PATHS.contains(path(request));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        var cachedRequest = new ContentCachingRequestWrapper(request, BODY_LIMIT);
        var cachedResponse = new ContentCachingResponseWrapper(response);
        try {
            chain.doFilter(cachedRequest, cachedResponse);
        } finally {
            try {
                log(cachedRequest, cachedResponse);
            } catch (RuntimeException e) {
                log.debug("Could not log the MCP OAuth request", e);
            }
            cachedResponse.copyBodyToResponse();
        }
    }

    private void log(ContentCachingRequestWrapper request, ContentCachingResponseWrapper response) {
        int status = response.getStatus();
        switch (path(request)) {
            case REGISTER -> {
                if (status == HttpServletResponse.SC_CREATED) {
                    JsonNode body = json(response.getContentAsByteArray());
                    log.info("MCP client registered: client_id={}, client_name={}, redirect_uris={}, from {}",
                            text(body, "client_id"), text(body, "client_name"), list(body, "redirect_uris"), from(request));
                } else {
                    JsonNode sent = json(request.getContentAsByteArray());
                    log.warn("MCP client registration refused: HTTP {} {}; client_name={}, redirect_uris={}, token_endpoint_auth_method={}, from {}",
                            status, reason(response), text(sent, "client_name"), list(sent, "redirect_uris"),
                            text(sent, "token_endpoint_auth_method"), from(request));
                }
            }
            case AUTHORIZE -> {
                String clientId = clean(request.getParameter("client_id"));
                String location = response.getHeader("Location");
                if (status >= 400) {
                    log.warn("MCP authorization refused: HTTP {}; client_id={}, redirect_uri={}, user={}, from {}",
                            status, clientId, clean(request.getParameter("redirect_uri")), user(request), from(request));
                } else if (location != null) {
                    MultiValueMap<String, String> result = UriComponentsBuilder.fromUriString(location).build().getQueryParams();
                    if (result.containsKey("code")) {
                        log.info("MCP authorization granted: client_id={}, user={}", clientId, user(request));
                    } else if (result.containsKey("error")) {
                        log.warn("MCP authorization refused: {} ({}); client_id={}, user={}, from {}",
                                clean(result.getFirst("error")), clean(decoded(result.getFirst("error_description"))),
                                clientId, user(request), from(request));
                    }
                    // Anything else is the way to the login form or the consent page.
                }
            }
            case TOKEN -> {
                String grant = clean(request.getParameter("grant_type"));
                String clientId = clean(request.getParameter("client_id"));
                if (status == HttpServletResponse.SC_OK) {
                    // Assistants refresh every few minutes; only the first token of a connection is news.
                    if ("refresh_token".equals(grant)) log.debug("MCP token refreshed: client_id={}", clientId);
                    else log.info("MCP token issued: grant_type={}, client_id={}", grant, clientId);
                } else {
                    log.warn("MCP token request refused: HTTP {} {}; grant_type={}, client_id={}, from {}",
                            status, reason(response), grant, clientId, from(request));
                }
            }
            case REVOKE -> {
                String clientId = clean(request.getParameter("client_id"));
                if (status == HttpServletResponse.SC_OK) log.info("MCP token revoked: client_id={}", clientId);
                else log.warn("MCP token revocation refused: HTTP {} {}; client_id={}, from {}",
                        status, reason(response), clientId, from(request));
            }
            default -> { }
        }
    }

    /** The MCP endpoint: a request that carried a token and was turned away, with the reason. */
    static AuthenticationEntryPoint logging(AuthenticationEntryPoint entryPoint) {
        return (request, response, exception) -> {
            if (request.getHeader("Authorization") != null)
                log.warn("MCP access token rejected: {}; from {}", clean(exception.getMessage()), from(request));
            entryPoint.commence(request, response, exception);
        };
    }

    private String user(HttpServletRequest request) {
        Authentication authentication = contexts.loadDeferredContext(request).get().getAuthentication();
        if (authentication == null || authentication instanceof AnonymousAuthenticationToken) return "-";
        return clean(authentication.getName());
    }

    private static String reason(ContentCachingResponseWrapper response) {
        JsonNode body = json(response.getContentAsByteArray());
        String error = text(body, "error");
        // The feature gate answers with a problem document instead: "The MCP server is switched off."
        if (error.equals("-")) return text(body, "detail");
        String description = text(body, "error_description");
        return description.equals("-") ? error : error + " (" + description + ")";
    }

    private static String path(HttpServletRequest request) {
        return request.getRequestURI().substring(request.getContextPath().length());
    }

    private static String from(HttpServletRequest request) {
        return clean(request.getRemoteAddr()) + " \"" + clean(request.getHeader("User-Agent")) + "\"";
    }

    private static JsonNode json(byte[] content) {
        if (content == null || content.length == 0) return null;
        try {
            return JSON.readTree(content);
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static String text(JsonNode node, String field) {
        if (node == null || node.path(field).isMissingNode() || node.path(field).isNull()) return "-";
        return clean(node.path(field).asString(""));
    }

    private static String list(JsonNode node, String field) {
        if (node == null || !node.path(field).isArray()) return "-";
        return clean(node.path(field).valueStream().map(value -> value.asString("")).toList().toString());
    }

    private static String decoded(String value) {
        if (value == null) return null;
        try {
            return java.net.URLDecoder.decode(value, java.nio.charset.StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            return value;
        }
    }

    /** Request values end up in the log: no line breaks or control characters, and not too long. */
    static String clean(String value) {
        if (value == null || value.isBlank()) return "-";
        String flat = value.replaceAll("\\p{Cntrl}", "?");
        return flat.length() > 300 ? flat.substring(0, 300) + "…" : flat;
    }
}
