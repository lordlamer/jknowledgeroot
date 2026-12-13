package org.knowledgeroot.app.diagram;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.util.Locale;

/**
 * Where the draw.io editor comes from (roadmap 1.3): {@code KR_DRAWIO_URL}, by default embed.diagrams.net. In embed
 * mode the diagram stays in the browser and goes to the page only as an attachment; the editor's code is loaded from
 * this address, so an installation that must not contact other services runs its own draw.io and names it here, or
 * leaves it empty to hide diagrams. Only HTTPS addresses are accepted (HTTP for localhost).
 */
@Slf4j
@Component
public class DrawioSettings {
    private final String url;

    public DrawioSettings(@Value("${knowledgeroot.drawio.url:https://embed.diagrams.net}") String configured) {
        this.url = validate(configured);
    }

    /** The editor address without a trailing slash, or null when diagrams are switched off. */
    public String url() { return url; }

    public boolean enabled() { return url != null; }

    static String validate(String configured) {
        if (configured == null || configured.isBlank()) return null;
        try {
            URI uri = URI.create(configured.trim());
            String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
            String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase(Locale.ROOT);
            boolean local = host.equals("localhost") || host.equals("127.0.0.1");
            if (host.isEmpty() || uri.getRawQuery() != null || uri.getRawFragment() != null || uri.getUserInfo() != null
                    || !(scheme.equals("https") || (scheme.equals("http") && local))) {
                throw new IllegalArgumentException("not an https address");
            }
            String value = uri.toString();
            return value.endsWith("/") ? value.substring(0, value.length() - 1) : value;
        } catch (IllegalArgumentException ex) {
            log.warn("KR_DRAWIO_URL is not a valid https address; diagrams are switched off.");
            return null;
        }
    }
}
