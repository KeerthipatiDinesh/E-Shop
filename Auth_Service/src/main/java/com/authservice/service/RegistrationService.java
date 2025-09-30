package com.authservice.service;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.authservice.dto.RegisterRequest;
import com.authservice.dto.Response;
import com.authservice.dto.ResponseStatus;
import com.authservice.entity.Role;
import com.authservice.entity.User;
import com.authservice.repository.UserRepository;
import com.authservice.util.JwtUtil;
import com.authservice.util.SessionUtil;

@Service
public class RegistrationService {

    private static final Logger log = LoggerFactory.getLogger(RegistrationService.class);

    private final UserRepository userRepository;
    private final RedisTemplate<String, String> redis;
    private final PasswordEncoder encoder;
    private final JwtUtil jwtUtil;
    private final SessionUtil sessionUtil;
    
    private static final String PASSWORD_PATTERN =
            "^(?=.*[0-9])" +             // at least one digit
            "(?=.*[a-z])" +             // at least one lowercase
            "(?=.*[A-Z])" +             // at least one uppercase
            "(?=.*[@#$%^&+=!?.*_-])" + // at least one special char
            "(?=\\S+$)" +               // no whitespace
            ".{8,20}$";                 // length 8-20

    private static final Pattern pattern = Pattern.compile(PASSWORD_PATTERN);

    public RegistrationService(UserRepository userRepository, RedisTemplate<String, String> redis,
            PasswordEncoder encoder, JwtUtil jwtUtil, SessionUtil sessionUtil) {
        this.userRepository = userRepository;
        this.redis = redis;
        this.encoder = encoder;
        this.jwtUtil = jwtUtil;
        this.sessionUtil = sessionUtil;
    }

    private void validatePassword(String password) {
        if (password == null || !pattern.matcher(password).matches()) {
            throw new IllegalArgumentException(
                    "Password must be 8-20 characters long, include at least one uppercase letter, one lowercase letter, one digit, and one special character"
            );
        }
    }
    
    public Response<Map<String, Object>> completeRegistration(RegisterRequest req) {
        log.debug("completeRegistration called: sessionId={}, emailVerified? check", req.getSessionId());
        String key = "OTP_SESSION:" + req.getSessionId();
        String status = (String) redis.opsForHash().get(key, "status");
        String email = (String) redis.opsForHash().get(key, "email");

        log.debug("OTP session key={} status={} email={}", key, status, email);

        if (status == null || !"VERIFIED".equals(status)) {
            log.warn("completeRegistration - OTP not verified for sessionId={}", req.getSessionId());
            throw new IllegalArgumentException("OTP verification required");
        }
        if (userRepository.findByEmail(email).isPresent()) {
            log.warn("completeRegistration - email already exists: {}", email);
            throw new IllegalArgumentException("Email already exists");
        }
        if (req.getMobile() != null && userRepository.findByMobile(req.getMobile()).isPresent()) {
            log.warn("completeRegistration - mobile already exists: {}", req.getMobile());
            throw new IllegalArgumentException("Mobile already exists");
        }
        
        validatePassword(req.getPassword());

        User user = User.builder().email(email).name(req.getName()).mobile(req.getMobile())
                .password(encoder.encode(req.getPassword())).role(req.getRole() == null ? Role.USER : req.getRole())
                .build();

        User saved = userRepository.save(user);
        log.info("completeRegistration - saved user id={}", saved.getId());

        String sessionId = req.getSessionId();
        String accessToken = jwtUtil.generateToken(saved.getId().toString(), saved.getRole());
        String refreshToken = UUID.randomUUID().toString();

        redis.opsForValue().set("SESSION:" + sessionId, saved.getId().toString(), Duration.ofMinutes(15));
        redis.opsForValue().set("REFRESH:" + refreshToken, sessionId, Duration.ofDays(7));
        log.debug("completeRegistration - created session and refresh for sessionId={}, refreshToken={}", sessionId, refreshToken);

        Map<String, Object> responseData = new HashMap<>();
        responseData.put("user", saved);
        responseData.put("accessToken", accessToken);
        responseData.put("refreshToken", refreshToken);
        responseData.put("sessionId", sessionId);

        return new Response<>(ResponseStatus.SUCCESS, "User registered successfully", responseData);
    }
}




//package com.authservice.service;
//
//import java.time.Duration;
//import java.util.HashMap;
//import java.util.Map;
//import java.util.UUID;
//
//import org.springframework.data.redis.core.RedisTemplate;
//import org.springframework.security.crypto.password.PasswordEncoder;
//import org.springframework.stereotype.Service;
//
//import com.authservice.dto.RegisterRequest;
//import com.authservice.dto.Response;
//import com.authservice.dto.ResponseStatus;
//import com.authservice.entity.Role;
//import com.authservice.entity.User;
//import com.authservice.repository.UserRepository;
//import com.authservice.util.JwtUtil;
//import com.authservice.util.SessionUtil;
//
//@Service
//public class RegistrationService {
//
//	private final UserRepository userRepository;
//	private final RedisTemplate<String, String> redis;
//	private final PasswordEncoder encoder;
//	private final JwtUtil jwtUtil;
//	private final SessionUtil sessionUtil;
//
//	public RegistrationService(UserRepository userRepository, RedisTemplate<String, String> redis,
//			PasswordEncoder encoder, JwtUtil jwtUtil, SessionUtil sessionUtil) {
//		this.userRepository = userRepository;
//		this.redis = redis;
//		this.encoder = encoder;
//		this.jwtUtil = jwtUtil;
//		this.sessionUtil = sessionUtil;
//	}
//
//	public Response<Map<String, Object>> completeRegistration(RegisterRequest req) {
//		String key = "OTP_SESSION:" + req.getSessionId();
//		String status = (String) redis.opsForHash().get(key, "status");
//		String email = (String) redis.opsForHash().get(key, "email");
//
//		if (status == null || !"VERIFIED".equals(status)) {
//			throw new IllegalArgumentException("OTP verification required");
//		}
//		if (userRepository.findByEmail(email).isPresent()) {
//			throw new IllegalArgumentException("Email already exists");
//		}
//		if (req.getMobile() != null && userRepository.findByMobile(req.getMobile()).isPresent()) {
//			throw new IllegalArgumentException("Mobile already exists");
//		}
//
//		User user = User.builder().email(email).name(req.getName()).mobile(req.getMobile())
//				.password(encoder.encode(req.getPassword())).role(req.getRole() == null ? Role.USER : req.getRole())
//				.build();
//
//		User saved = userRepository.save(user);
//
//		String sessionId = req.getSessionId();
//		// Auto-login session
//		String accessToken = jwtUtil.generateToken(saved.getId().toString(), saved.getRole());
//		String refreshToken = UUID.randomUUID().toString();
//
//		redis.opsForValue().set("SESSION:" + sessionId, saved.getId().toString(), Duration.ofMinutes(15));
//		redis.opsForValue().set("REFRESH:" + refreshToken, sessionId, Duration.ofDays(7));
//
//		Map<String, Object> responseData = new HashMap<>();
//		responseData.put("user", saved);
//		responseData.put("accessToken", accessToken);
//		responseData.put("refreshToken", refreshToken);
//		responseData.put("sessionId", sessionId);
//
//		return new Response<>(ResponseStatus.SUCCESS, "User registered successfully", responseData);
//	}
//}
