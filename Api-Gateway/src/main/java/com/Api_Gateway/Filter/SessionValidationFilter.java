package com.Api_Gateway.Filter;

import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
public class SessionValidationFilter extends AbstractGatewayFilterFactory<SessionValidationFilter.Config> {

    private final RedisTemplate<String, String> redisTemplate;

    public SessionValidationFilter(RedisTemplate<String, String> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public GatewayFilter apply(Config config) {
        return (exchange, chain) -> {
            String sessionId = exchange.getRequest().getHeaders().getFirst("X-Session-Id");

            if (sessionId == null || redisTemplate.opsForValue().get("SESSION:" + sessionId) == null) {
                exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
                return exchange.getResponse().setComplete();
            }

            return chain.filter(exchange);
        };
    }

    public static class Config {}
}
