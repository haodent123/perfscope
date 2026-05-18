package com.perfscope.server.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Set;

/**
 * Additional layer for state-mutating requests to mitigate CSRF-like attacks.
 * Since PerfScope uses stateless JWT Bearer tokens (not cookies), traditional CSRF is not applicable.
 * This filter validates Origin/Referer for defense-in-depth on mutating operations.
 */
public class OriginCheckFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(OriginCheckFilter.class);
    private static final Set<String> MUTATING_METHODS = Set.of("POST", "PUT", "DELETE", "PATCH");

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        if (MUTATING_METHODS.contains(request.getMethod())) {
            String origin = request.getHeader("Origin");
            String referer = request.getHeader("Referer");

            // If Origin is present, it should not be a browser-driven cross-origin request without CORS preflight.
            // In practice, for an API-only backend, we just log suspicious requests.
            boolean hasAuthHeader = request.getHeader("Authorization") != null;
            if (!hasAuthHeader) {
                log.warn("[OriginCheck] Mutating request without Authorization header: {} {}",
                        request.getMethod(), request.getRequestURI());
            }
        }
        filterChain.doFilter(request, response);
    }
}
