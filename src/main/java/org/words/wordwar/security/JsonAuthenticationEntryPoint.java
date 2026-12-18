package org.words.wordwar.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;

/** A request without a usable token gets a 401 with a JSON {"error": reason}, like every other API error. */
@Component
public class JsonAuthenticationEntryPoint implements AuthenticationEntryPoint {

    // Sets the 401 and the standard WWW-Authenticate header, which says why the token was refused
    private final BearerTokenAuthenticationEntryPoint bearerEntryPoint = new BearerTokenAuthenticationEntryPoint();

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException authException) throws IOException {
        bearerEntryPoint.commence(request, response, authException);

        // A token was sent but refused (expired, bad signature), or there was no token at all.
        // Both messages are fixed text, so they can go into the JSON as they are
        String error = authException instanceof OAuth2AuthenticationException
                ? "Your login has expired or isn't valid. Log in again"
                : "Log in first";
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write("{\"error\":\"" + error + "\"}");
    }
}
