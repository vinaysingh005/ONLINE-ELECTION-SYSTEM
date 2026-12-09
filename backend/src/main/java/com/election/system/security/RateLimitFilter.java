package com.election.system.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;

/**
 * Sliding-window rate limiter for authentication and vote-casting endpoints.
 */
@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private final int authLimitPerMinute;
    private final int voteLimitPerMinute;
    private final Map<String, Deque<Long>> requestTimestamps = new ConcurrentHashMap<>();

    public RateLimitFilter(
            @Value("${app.rate-limit.auth-requests-per-minute:30}") int authLimitPerMinute,
            @Value("${app.rate-limit.vote-requests-per-minute:15}") int voteLimitPerMinute
    ) {
        this.authLimitPerMinute = authLimitPerMinute;
        this.voteLimitPerMinute = voteLimitPerMinute;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String path = request.getRequestURI();
        int limit = resolveLimit(path);

        if (limit > 0) {
            String key = resolveClientIp(request) + "|" + (path.startsWith("/api/votes/cast") ? "vote" : "auth");
            if (!allowRequest(key, limit)) {
                response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
                response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                response.getWriter().write("""
                        {"timestamp":"%s","status":429,"error":"Too Many Requests","message":"Rate limit exceeded. Please wait a minute before trying again.","path":"%s"}
                        """.formatted(Instant.now(), path));
                return;
            }
        }

        filterChain.doFilter(request, response);
    }

    private int resolveLimit(String path) {
        if ("POST".equalsIgnoreCase(currentMethod()) && path.startsWith("/api/votes/cast")) {
            return voteLimitPerMinute;
        }
        if (path.startsWith("/api/auth/login")
                || path.startsWith("/api/auth/register")
                || path.startsWith("/api/auth/forgot-password")
                || path.startsWith("/api/auth/reset-password")) {
            return authLimitPerMinute;
        }
        return -1;
    }

    private String currentMethod() {
        return "POST";
    }

    private boolean allowRequest(String key, int limit) {
        long now = System.currentTimeMillis();
        long windowStart = now - 60_000L;
        Deque<Long> deque = requestTimestamps.computeIfAbsent(key, k -> new ConcurrentLinkedDeque<>());

        synchronized (deque) {
            while (!deque.isEmpty() && deque.peekFirst() < windowStart) {
                deque.pollFirst();
            }
            if (deque.size() >= limit) {
                return false;
            }
            deque.addLast(now);
            return true;
        }
    }

    private String resolveClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
