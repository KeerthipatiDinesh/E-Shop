package com.authservice.service;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.authservice.dto.Response;
import com.authservice.dto.ResponseStatus;
import com.authservice.entity.User;
import com.authservice.repository.UserRepository;
import com.authservice.util.JwtUtil;
import com.authservice.util.SessionUtil;

@Service
public class LoginService {

    private static final Logger log = LoggerFactory.getLogger(LoginService.class);

    private final UserRepository userRepository;
    private final RedisTemplate<String, String> redis;
    private final JwtUtil jwtUtil;
    private final PasswordEncoder encoder;
    private final EmailOtpService emailOtpService;
    private final SessionUtil sessionUtil;

    public LoginService(UserRepository userRepository, RedisTemplate<String, String> redis,
                        JwtUtil jwtUtil, PasswordEncoder encoder, EmailOtpService emailOtpService, SessionUtil sessionUtil) {
        this.userRepository = userRepository;
        this.redis = redis;
        this.jwtUtil = jwtUtil;
        this.encoder = encoder;
        this.emailOtpService = emailOtpService;
        this.sessionUtil = sessionUtil;
    }

    public Response<Map<String, String>> sendLoginOtp(String email) {
        log.debug("sendLoginOtp called for email={}", email);
        Optional<User> userOpt = userRepository.findByEmail(email);
        if (userOpt.isEmpty()) {
            log.warn("sendLoginOtp - no account for email={}", email);
            return new Response<>(ResponseStatus.NOT_FOUND, "No account with this email");
        }

        Response<Map<String, String>> resp = emailOtpService.sendOtp(email, "LOGIN");
        log.debug("sendLoginOtp response for email={} : code={}, message={}",
                email, resp.getCode(), resp.getMessage());
        return resp; // reuse OTP logic
    }

    public Response<Map<String, Object>> verifyOtpAndPassword(String sessionId, String otp, String password) {
        log.debug("verifyOtpAndPassword called: sessionId={}, otpPresent={}, passwordProvided={}",
                sessionId, otp != null, password != null);

        String key = "OTP_SESSION:" + sessionId;
        Object storedOtpObj = redis.opsForHash().get(key, "otp");
        String storedOtp = storedOtpObj == null ? null : storedOtpObj.toString();
        Object emailObj = redis.opsForHash().get(key, "email");
        String email = emailObj == null ? null : emailObj.toString();

        log.debug("Redis OTP key={} storedOtpPresent={} email={}", key, storedOtp != null, email);

        if (storedOtp == null || !storedOtp.equals(otp)) {
            log.warn("verifyOtpAndPassword - invalid OTP for sessionId={}", sessionId);
            return new Response<>(ResponseStatus.BAD_REQUEST, "Invalid OTP");
        }

        User user = userRepository.findByEmail(email).orElseThrow();
        if (!encoder.matches(password, user.getPassword())) {
            log.warn("verifyOtpAndPassword - invalid password for email={}", email);
            return new Response<>(ResponseStatus.UNAUTHORIZED, "Invalid password");
        }

        String accessToken = jwtUtil.generateToken(user.getId().toString(), user.getRole());
        String refreshToken = UUID.randomUUID().toString();

        log.debug("verifyOtpAndPassword - generated accessToken jwsLen={} refreshToken={} for userId={}",
                accessToken != null ? accessToken.length() : 0, refreshToken, user.getId());

        redis.opsForValue().set("SESSION:" + sessionId, user.getId().toString(), Duration.ofMinutes(15));
        redis.opsForValue().set("REFRESH:" + refreshToken, sessionId, Duration.ofDays(7));
        log.debug("verifyOtpAndPassword - redis set SESSION:{} and REFRESH:{}", sessionId, refreshToken);

        Map<String, Object> responseData = new HashMap<>();
        responseData.put("user", user);
        responseData.put("accessToken", accessToken);
        responseData.put("refreshToken", refreshToken);
        responseData.put("sessionId", sessionId);

        log.info("User logged in: userId={} sessionId={}", user.getId(), sessionId);
        return new Response<>(ResponseStatus.SUCCESS, "Login successful", responseData);
    }
}



//package com.authservice.service;
//
//import java.time.Duration;
//import java.util.HashMap;
//import java.util.Map;
//import java.util.Optional;
//import java.util.UUID;
//
//import org.springframework.data.redis.core.RedisTemplate;
//import org.springframework.security.crypto.password.PasswordEncoder;
//import org.springframework.stereotype.Service;
//
//import com.authservice.dto.Response;
//import com.authservice.dto.ResponseStatus;
//import com.authservice.entity.User;
//import com.authservice.repository.UserRepository;
//import com.authservice.util.JwtUtil;
//import com.authservice.util.SessionUtil;
//
//@Service
//public class LoginService {
//
//    private final UserRepository userRepository;
//    private final RedisTemplate<String, String> redis;
//    private final JwtUtil jwtUtil;
//    private final PasswordEncoder encoder;
//    private final EmailOtpService emailOtpService;
//    private final SessionUtil sessionUtil;
//
//    public LoginService(UserRepository userRepository, RedisTemplate<String, String> redis,
//                        JwtUtil jwtUtil, PasswordEncoder encoder,EmailOtpService emailOtpService,SessionUtil sessionUtil) {
//        this.userRepository = userRepository;
//        this.redis = redis;
//        this.jwtUtil = jwtUtil;
//        this.encoder = encoder;
//        this.emailOtpService= emailOtpService;
//        this.sessionUtil = sessionUtil;
//    }
//
//    public Response<Map<String, String>> sendLoginOtp(String email) {
//        Optional<User> userOpt = userRepository.findByEmail(email);
//        if (userOpt.isEmpty()) {
//            return new Response<>(ResponseStatus.NOT_FOUND, "No account with this email");
//        }
//
//        return emailOtpService.sendOtp(email, "LOGIN"); // reuse OTP logic
//    }
//
//    public Response<Map<String, Object>> verifyOtpAndPassword(String sessionId, String otp, String password) {
//        String key = "OTP_SESSION:" + sessionId;
//        String storedOtp = (String) redis.opsForHash().get(key, "otp");
//        String email = (String) redis.opsForHash().get(key, "email");
//
//        if (storedOtp == null || !storedOtp.equals(otp)) {
//            return new Response<>(ResponseStatus.BAD_REQUEST, "Invalid OTP");
//        }
//
//        User user = userRepository.findByEmail(email).orElseThrow();
//        if (!encoder.matches(password, user.getPassword())) {
//            return new Response<>(ResponseStatus.UNAUTHORIZED, "Invalid password");
//        }
//
//        String accessToken = jwtUtil.generateToken(user.getId().toString(), user.getRole());
//        String refreshToken = UUID.randomUUID().toString();
//
//        redis.opsForValue().set("SESSION:" + sessionId, user.getId().toString(), Duration.ofMinutes(15));
//        redis.opsForValue().set("REFRESH:" + refreshToken, sessionId, Duration.ofDays(7));
//
//        Map<String, Object> responseData = new HashMap<>();
//        responseData.put("user", user);
//        responseData.put("accessToken", accessToken);
//        responseData.put("refreshToken", refreshToken);
//        responseData.put("sessionId", sessionId);
//
//        return new Response<>(ResponseStatus.SUCCESS, "Login successful", responseData);
//    }
//}
