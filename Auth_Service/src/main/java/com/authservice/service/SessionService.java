package com.authservice.service;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import com.authservice.dto.Response;
import com.authservice.dto.ResponseStatus;
import com.authservice.util.JwtUtil;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

@Service
public class SessionService {

    private static final Logger log = LoggerFactory.getLogger(SessionService.class);

    @Value("${jwt.secret}")
    private String jwtSecret;

    private final RedisTemplate<String, String> redis;
    private final JwtUtil jwtUtil;

    public SessionService(RedisTemplate<String, String> redis, JwtUtil jwtUtil) {
        this.redis = redis;
        this.jwtUtil = jwtUtil;
    }

    public Response<Map<String, String>> refreshAccessToken(String refreshToken) {
        log.debug("refreshAccessToken called with refreshTokenPresent={}", refreshToken != null);
        if (refreshToken == null) throw new IllegalArgumentException("Refresh token required");

        if (Boolean.TRUE.equals(redis.hasKey("BLACKLIST_REFRESH:" + refreshToken))) {
            log.warn("refreshAccessToken - refresh token is blacklisted: {}", refreshToken);
            throw new IllegalArgumentException("Refresh token has been revoked");
        }

        String sessionId = redis.opsForValue().get("REFRESH:" + refreshToken);
        log.debug("refreshAccessToken - REFRESH:{} => sessionId={}", refreshToken, sessionId);
        if (sessionId == null) throw new IllegalArgumentException("Invalid or expired refresh token");

        if (redis.opsForValue().get("SESSION:" + sessionId) == null) {
            log.warn("refreshAccessToken - session expired for sessionId={}", sessionId);
            throw new IllegalArgumentException("Session expired, please login again");
        }

        String userId = redis.opsForValue().get("SESSION:" + sessionId);
        String accessToken = jwtUtil.generateToken(userId, null);
        log.info("refreshAccessToken - new access token generated for userId={} sessionId={}", userId, sessionId);

        return new Response<>(ResponseStatus.SUCCESS, "Access token refreshed",
                Map.of("accessToken", accessToken, "sessionId", sessionId));
    }

    public void logout(String sessionId, String refreshToken, Long userId, String accessToken) {
        log.debug("logout called: sessionId={}, refreshTokenPresent={}, userId={}, accessTokenPresent={}",
                sessionId, refreshToken != null, userId, accessToken != null);

        if (sessionId != null) {
            redis.delete("SESSION:" + sessionId);
            log.debug("logout - deleted SESSION:{}", sessionId);
        }
        if (refreshToken != null) {
            redis.delete("REFRESH:" + refreshToken);
            redis.opsForValue().set("BLACKLIST_REFRESH:" + refreshToken, "true", Duration.ofDays(7));
            log.debug("logout - deleted REFRESH:{} and blacklisted refresh", refreshToken);
        }
        if (userId != null) {
            redis.delete("userProfile:" + userId);
            log.debug("logout - deleted userProfile:{}", userId);
        }

        if (accessToken != null) {
            try {
                Claims claims = Jwts.parserBuilder()
                        .setSigningKey(jwtSecret.getBytes(StandardCharsets.UTF_8))
                        .build()
                        .parseClaimsJws(accessToken)
                        .getBody();

                long ttl = claims.getExpiration().getTime() - System.currentTimeMillis();
                if (ttl > 0) {
                    redis.opsForValue().set("BLACKLIST:" + accessToken, "true", Duration.ofMillis(ttl));
                    log.debug("logout - blacklisted access token with TTL ms={}", ttl);
                } else {
                    redis.opsForValue().set("BLACKLIST:" + accessToken, "true", Duration.ofMinutes(15));
                    log.debug("logout - blacklisted access token with fallback TTL 15m");
                }
            } catch (Exception e) {
                log.warn("logout - token parse failed, blacklisting full token fallback: {}", e.getMessage());
                redis.opsForValue().set("BLACKLIST:" + accessToken, "true", Duration.ofMinutes(15));
            }
        }
    }
}






//package com.authservice.service;
//
//import java.nio.charset.StandardCharsets;
//import java.time.Duration;
//import java.util.Map;
//
//import org.springframework.beans.factory.annotation.Value;
//import org.springframework.data.redis.core.RedisTemplate;
//import org.springframework.stereotype.Service;
//
//import com.authservice.dto.Response;
//import com.authservice.dto.ResponseStatus;
//import com.authservice.util.JwtUtil;
//
//import io.jsonwebtoken.Claims;
//import io.jsonwebtoken.Jwts;
//import io.jsonwebtoken.security.Keys;
//
//@Service
//public class SessionService {
//
//	@Value("${jwt.secret}")
//	private String jwtSecret;
//
//    private final RedisTemplate<String, String> redis;
//    private final JwtUtil jwtUtil;
//
//    public SessionService(RedisTemplate<String, String> redis, JwtUtil jwtUtil) {
//        this.redis = redis;
//        this.jwtUtil = jwtUtil;
//    }
//
//    public Response<Map<String, String>> refreshAccessToken(String refreshToken) {
//        if (refreshToken == null) throw new IllegalArgumentException("Refresh token required");
//
//        // ❌ If refresh token is blacklisted
//        if (Boolean.TRUE.equals(redis.hasKey("BLACKLIST_REFRESH:" + refreshToken))) {
//            throw new IllegalArgumentException("Refresh token has been revoked");
//        }
//
//        String sessionId = redis.opsForValue().get("REFRESH:" + refreshToken);
//        if (sessionId == null) throw new IllegalArgumentException("Invalid or expired refresh token");
//
//        if (redis.opsForValue().get("SESSION:" + sessionId) == null) {
//            throw new IllegalArgumentException("Session expired, please login again");
//        }
//
//        String userId = redis.opsForValue().get("SESSION:" + sessionId);
//        String accessToken = jwtUtil.generateToken(userId, null);
//
//        return new Response<>(ResponseStatus.SUCCESS, "Access token refreshed",
//                Map.of("accessToken", accessToken, "sessionId", sessionId));
//    }
//
//
//    public void logout(String sessionId, String refreshToken, Long userId, String accessToken) {
//        if (sessionId != null) redis.delete("SESSION:" + sessionId);
//        if (refreshToken != null) {
//            redis.delete("REFRESH:" + refreshToken);
//            redis.opsForValue().set("BLACKLIST_REFRESH:" + refreshToken, "true", Duration.ofDays(7));
//        }
//        if (userId != null) redis.delete("userProfile:" + userId);
//
//        if (accessToken != null) {
//            try {
//                Claims claims = Jwts.parserBuilder()
//                        .setSigningKey(jwtSecret.getBytes(StandardCharsets.UTF_8))
//                        .build()
//                        .parseClaimsJws(accessToken)
//                        .getBody();
//
//                long ttl = claims.getExpiration().getTime() - System.currentTimeMillis();
//                if (ttl > 0) {
//                    redis.opsForValue().set("BLACKLIST:" + accessToken, "true", Duration.ofMillis(ttl));
//                }
//            } catch (Exception ignored) {
//                // if parsing fails, still block token with default 15 min
//                redis.opsForValue().set("BLACKLIST:" + accessToken, "true", Duration.ofMinutes(15));
//            }
//        }
//    }
//
//
//}
//
