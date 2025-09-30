package com.Api_Gateway.Filter;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import reactor.core.publisher.Mono;

@Component
public class RemoveInternalHeaderFilter implements GlobalFilter {

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        var mutated = exchange.getRequest().mutate()
                .headers(h -> h.remove("X-Internal-Secret"))
                .build();
        return chain.filter(exchange.mutate().request(mutated).build());
    }

	
}
