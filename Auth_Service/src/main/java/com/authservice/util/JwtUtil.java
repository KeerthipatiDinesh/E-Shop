package com.authservice.util;

import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.Date;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.authservice.entity.Role;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;

@Component
public class JwtUtil {

	private static final Logger log = LoggerFactory.getLogger(JwtUtil.class);

	@Value("${jwt.secret}")
	private String secret;

	@Value("${jwt.access-token.expiry-ms}")
	private long expiryMs;

	private Key key() {
//		byte[] keyBytes = Base64.getDecoder().decode(secret);
//		return Keys.hmacShaKeyFor(keyBytes);
	    return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));

	}

	public String generateToken(String userId, Role role) {
		Date now = new Date();
		Date expiry = new Date(System.currentTimeMillis() + expiryMs);

		log.info("🛠 Generating token | userId={} | role={} | expiry={}", userId, role, expiry);

		var builder = Jwts.builder().setSubject(userId).setIssuedAt(now).setExpiration(expiry);

		if (role != null) {
			builder.claim("role", role.name());
		}

		String token = builder.signWith(key(), SignatureAlgorithm.HS256) // ✅ force HS256
				.compact();

		log.debug("✅ Token generated successfully");
		return token;
	}

	public Claims parse(String token) {
		log.info("🔍 Parsing token...");

		Claims claims = Jwts.parserBuilder().setSigningKey(key()).build().parseClaimsJws(token).getBody();

		log.info("📜 Token parsed | subject={} | role={} | exp={}", claims.getSubject(), claims.get("role"),
				claims.getExpiration());

		return claims;
	}
}
