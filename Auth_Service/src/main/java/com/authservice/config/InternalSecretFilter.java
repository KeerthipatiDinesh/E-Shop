package com.authservice.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.env.Environment;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Filter that enforces X-Internal-Secret on /auth/internal/** endpoints.
 * Only filters requests matching that path; other requests are ignored.
 */
public class InternalSecretFilter extends OncePerRequestFilter {

    private final String headerName = "X-Internal-Secret";
    private final String expectedSecret;
    private final AntPathMatcher matcher = new AntPathMatcher();

    public InternalSecretFilter(String expectedSecret) {
        this.expectedSecret = expectedSecret;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) throws ServletException {
        // Only filter URIs that match /auth/internal/**
        String path = request.getRequestURI();
        return !matcher.match("/auth/internal/**", path);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String provided = request.getHeader(headerName);
        if (provided == null || !provided.equals(expectedSecret)) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.setContentType("application/json");
            response.getWriter().write("{\"error\":\"Forbidden: invalid internal secret\"}");
            return;
        }
        filterChain.doFilter(request, response);
    }
}