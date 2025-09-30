package com.orderservice.filter;


import java.io.IOException;
import java.util.concurrent.TimeUnit;

import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class IdempotencyFilter extends OncePerRequestFilter {

    private final RedisTemplate<String, String> redis;

    public IdempotencyFilter(RedisTemplate<String, String> redis) {
        this.redis = redis;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {

        // Only protect the checkout endpoint (POST /orders/checkout)
        if ("POST".equalsIgnoreCase(req.getMethod()) && req.getServletPath().equals("/orders/checkout")) {
            String idempotencyKey = req.getHeader("Idempotency-Key");
            if (idempotencyKey == null || idempotencyKey.isBlank()) {
                res.setStatus(HttpStatus.BAD_REQUEST.value());
                res.getWriter().write("{\"message\":\"Missing Idempotency-Key header\"}");
                return;
            }

            String redisKey = "IDEMPOTENCY:" + idempotencyKey;
            Boolean exists = redis.hasKey(redisKey);
            if (Boolean.TRUE.equals(exists)) {
                String current = redis.opsForValue().get(redisKey);
                // if IN_PROGRESS or final order id exists -> return conflict or indicate in-progress
                if ("IN_PROGRESS".equals(current)) {
                    res.setStatus(HttpStatus.CONFLICT.value());
                    res.getWriter().write("{\"message\":\"Request already in progress\"}");
                    return;
                } else {
                    res.setStatus(HttpStatus.CONFLICT.value());
                    res.getWriter().write("{\"message\":\"Duplicate request\",\"orderId\":\"" + current + "\"}");
                    return;
                }
            }

            // Reserve the idempotency key for a short TTL
            redis.opsForValue().set(redisKey, "IN_PROGRESS", 30, TimeUnit.MINUTES);

            try {
                chain.doFilter(req, res);
            } finally {
                // Do NOT remove the key here — the OrderService will set the final value (orderId)
                // This avoids race conditions where the filter removes it before the service writes final id.
            }
            return;
        }

        chain.doFilter(req, res);
    }
}
