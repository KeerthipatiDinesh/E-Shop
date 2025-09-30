package com.Api_Gateway.Filter;

import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.Base64;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import reactor.core.publisher.Mono;

@Component
public class JwtAuthFilter extends AbstractGatewayFilterFactory<JwtAuthFilter.Config> {

	private static final Logger log = LoggerFactory.getLogger(JwtAuthFilter.class);

	private final Key signingKey;
	private final RedisTemplate<String, String> redis;

	private static final String BLACKLIST_PREFIX = "BLACKLIST:";

	// <<< IMPORTANT: call super(Config.class) here
	public JwtAuthFilter(@Value("${jwt.secret}") String secret, RedisTemplate<String, String> redis) {
		super(Config.class);
//		byte[] keyBytes = Base64.getDecoder().decode(secret);
		byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
		this.signingKey = Keys.hmacShaKeyFor(keyBytes);
		this.redis = redis;
		log.info("JwtAuthFilter initialized | key bits={}", signingKey.getEncoded().length * 8);
	}

	@Override
	public GatewayFilter apply(Config config) {
		return (exchange, chain) -> {
			String path = exchange.getRequest().getURI().getPath();
			log.debug("🔍 JwtAuthFilter triggered for path: {}", path);

			if (path.startsWith("/auth/register") || path.startsWith("/auth/login") || path.startsWith("/auth/refresh")
					|| path.startsWith("/auth/logout") || path.startsWith("/auth/forgot-password") || path.equals("/")
					|| path.startsWith("/public") || path.startsWith("/landing")) {
				log.debug("🌐 Public endpoint detected | skipping JWT validation");
				return chain.filter(exchange);
			}

			String authHeader = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
			if (authHeader == null || !authHeader.startsWith("Bearer ")) {
				log.warn("⚠ Missing or invalid Authorization header");
				return onError(exchange, HttpStatus.UNAUTHORIZED, "Missing or invalid Authorization header");
			}

			try {
				String token = authHeader.substring(7);

				// Parse & validate token first (this ensures we can read jti etc)
				Claims claims = Jwts.parserBuilder().setSigningKey(signingKey).build().parseClaimsJws(token).getBody();

				String jti = claims.getId(); // use jti if you store blacklist by jti
				if (jti != null && Boolean.TRUE.equals(redis.hasKey(BLACKLIST_PREFIX + jti))) {
					log.warn("🚫 Blocked blacklisted token by jti: {}", jti);
					return onError(exchange, HttpStatus.UNAUTHORIZED, "Token has been revoked (logout)");
				}
				// fallback full-token key check if you used that previously:
				if (Boolean.TRUE.equals(redis.hasKey(BLACKLIST_PREFIX + token))) {
					log.warn("🚫 Blocked blacklisted token (full token key)");
					return onError(exchange, HttpStatus.UNAUTHORIZED, "Token has been revoked (logout)");
				}

				log.info("✅ Token valid | subject={} | role={}", claims.getSubject(), claims.get("role"));

//				String sessionId = exchange.getRequest().getHeaders().getFirst("X-Session-Id");
//				if (sessionId == null || redis.opsForValue().get("SESSION:" + sessionId) == null) {
//					log.warn("⚠ Session expired or logged out | sessionId={}", sessionId);
//					return onError(exchange, HttpStatus.UNAUTHORIZED, "Session expired or logged out");
//				}

				var modifiedRequest = exchange.getRequest().mutate().header("X-User-Id", claims.getSubject())
						.header("X-Role", (String) claims.get("role")).build();

				var modifiedExchange = exchange.mutate().request(modifiedRequest).build();
				log.debug("➡ Headers injected | X-User-Id={} | X-Role={}", claims.getSubject(), claims.get("role"));

				return chain.filter(modifiedExchange);

			} catch (Exception e) {
				log.error("❌ Invalid or expired token", e);
				return onError(exchange, HttpStatus.UNAUTHORIZED, "Invalid or expired token");
			}
		};
	}

	private Mono<Void> onError(ServerWebExchange exchange, HttpStatus status, String message) {
		exchange.getResponse().setStatusCode(status);
		byte[] bytes = ("{\"error\":\"" + message + "\"}").getBytes(StandardCharsets.UTF_8);
		exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
		log.debug("🚨 Returning error response | status={} | message={}", status, message);
		return exchange.getResponse().writeWith(Mono.just(exchange.getResponse().bufferFactory().wrap(bytes)));
	}

	public static class Config {
	}
}
