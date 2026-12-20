package org.knowledgeroot.app.security.oidc;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.LogoutHandler;
import org.springframework.security.web.authentication.logout.LogoutSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;

/**
 * RP-initiated logout (roadmap 1.3): whoever signed in through the provider is also signed out there. The ID token
 * of the sign-in is kept in the session; before the session ends it is taken over into the request, and afterwards
 * the browser goes to the provider's end_session_endpoint, which sends it back to {@code /logout/success}. Without
 * that endpoint, with {@code KR_OIDC_PROVIDER_LOGOUT=false} or after a password sign-in it stays a local logout.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class OidcLogout implements LogoutHandler, LogoutSuccessHandler {
    static final String ID_TOKEN = OidcLogout.class.getName() + ".idToken";
    static final String SUCCESS_PATH = "/logout/success";
    private final OidcSettings settings;
    private final ObjectProvider<OidcClientRegistrations> registrations;

    /** Runs before the session is invalidated. */
    @Override
    public void logout(HttpServletRequest request, HttpServletResponse response, Authentication authentication) {
        var session = request.getSession(false);
        if (session != null && session.getAttribute(ID_TOKEN) instanceof String token) request.setAttribute(ID_TOKEN, token);
    }

    @Override
    public void onLogoutSuccess(HttpServletRequest request, HttpServletResponse response, Authentication authentication)
            throws IOException {
        String back = request.getContextPath() + SUCCESS_PATH;
        String endSession = request.getAttribute(ID_TOKEN) instanceof String token ? endSession(request, token) : null;
        response.sendRedirect(endSession == null ? back : endSession);
    }

    private String endSession(HttpServletRequest request, String idToken) {
        var repository = registrations.getIfAvailable();
        if (!settings.isProviderLogout() || repository == null || !repository.enabled()) return null;
        try {
            var registration = repository.findByRegistrationId(OidcClientRegistrations.ID);
            Object endpoint = registration == null ? null : registration.getProviderDetails().getConfigurationMetadata().get("end_session_endpoint");
            if (!(endpoint instanceof String url) || url.isBlank()) return null;
            String returnTo = ServletUriComponentsBuilder.fromContextPath(request).path(SUCCESS_PATH).build().toUriString();
            return UriComponentsBuilder.fromUriString(url)
                    .queryParam("id_token_hint", idToken)
                    .queryParam("client_id", registration.getClientId())
                    .queryParam("post_logout_redirect_uri", returnTo)
                    .encode().build().toUriString();
        } catch (RuntimeException ex) {
            // An unreachable provider must not keep anyone signed in here; the local logout already happened.
            log.warn("Signing out at the OpenID Connect provider is not possible: {}", ex.getMessage());
            return null;
        }
    }
}
