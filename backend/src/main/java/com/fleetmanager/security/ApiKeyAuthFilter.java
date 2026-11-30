package com.fleetmanager.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * API Key Authentication Filter
 * 
 * This filter validates API key from the "X-API-KEY" header on incoming requests.
 * - GET requests and /actuator/** endpoints are always allowed through
 * - POST/PUT requests to /api/nodes/heartbeat and /api/metrics require valid API key
 * - Invalid or missing API key returns 401 Unauthorized with JSON error response
 */
@Component
public class ApiKeyAuthFilter extends OncePerRequestFilter {

    @Value("${fleet.api.key}")
    private String configuredApiKey;

    private static final String API_KEY_HEADER = "X-API-KEY";
    private static final String[] REQUIRE_AUTH_PATHS = {
        "/api/nodes/heartbeat",
        "/api/metrics"
    };

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        String method = request.getMethod();
        String path = request.getRequestURI();

        // Allow GET requests to pass through
        if ("GET".equalsIgnoreCase(method)) {
            filterChain.doFilter(request, response);
            return;
        }

        // Allow /actuator/** to pass through regardless of method
        if (path.startsWith("/actuator")) {
            filterChain.doFilter(request, response);
            return;
        }

        // Check if this is a POST request to protected paths
        boolean isProtectedPath = false;
        if ("POST".equalsIgnoreCase(method)) {
            for (String protectedPath : REQUIRE_AUTH_PATHS) {
                if (path.startsWith(protectedPath)) {
                    isProtectedPath = true;
                    break;
                }
            }
        }

        // If protected, validate API key
        if (isProtectedPath) {
            String providedApiKey = request.getHeader(API_KEY_HEADER);

            if (providedApiKey == null || !providedApiKey.equals(configuredApiKey)) {
                sendUnauthorizedResponse(response);
                return;
            }

            // Set a simple authentication token to indicate the request is authenticated
            SecurityContextHolder.getContext()
                .setAuthentication(new ApiKeyAuthToken(providedApiKey));
        }

        filterChain.doFilter(request, response);
    }

    /**
     * Send 401 Unauthorized response with JSON error body
     */
    private void sendUnauthorizedResponse(HttpServletResponse response) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json");
        response.getWriter().write("{\"error\": \"Unauthorized\"}");
        response.getWriter().flush();
    }
}
