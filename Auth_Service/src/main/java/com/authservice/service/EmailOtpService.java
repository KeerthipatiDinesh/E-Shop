package com.authservice.service;

import java.time.Duration;
import java.util.Map;
import java.util.Random;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import com.authservice.dto.Response;
import com.authservice.dto.ResponseStatus;
import com.authservice.repository.UserRepository;
import com.authservice.util.SessionUtil;

@Service
public class EmailOtpService {

    private static final Logger log = LoggerFactory.getLogger(EmailOtpService.class);

    private final RedisTemplate<String, String> redis;
    private final SmtpService smtpService;
    private final SessionUtil sessionUtil;
    private final UserRepository userRepository;
    private final JavaMailSender mailSender;

    public EmailOtpService(RedisTemplate<String, String> redis, SmtpService smtpService, SessionUtil sessionUtil,
            UserRepository userRepository, JavaMailSender mailSender) {
        this.redis = redis;
        this.smtpService = smtpService;
        this.sessionUtil = sessionUtil;
        this.userRepository = userRepository;
        this.mailSender = mailSender;
    }

    private static final long OTP_EXPIRY_SECONDS = 300; // 5 min

    public Response<Map<String, String>> sendOtp(String email, String type) {
        log.debug("sendOtp called: email={}, type={}", email, type);
        if ("REGISTER".equals(type)) {
            if (userRepository.findByEmail(email).isPresent()) {
                log.warn("sendOtp REGISTER - email already registered: {}", email);
                return new Response<>(ResponseStatus.CONFLICT, "Email already registered. Please login.");
            }
        } else if ("LOGIN".equals(type)) {
            if (userRepository.findByEmail(email).isEmpty()) {
                log.warn("sendOtp LOGIN - email not registered: {}", email);
                return new Response<>(ResponseStatus.NOT_FOUND, "Email not registered. Please signup.");
            }
        }

        String otp = String.valueOf(new Random().nextInt(900000) + 100000);
        String sessionId = sessionUtil.generateSessionId(email, type);

        String key = "OTP_SESSION:" + sessionId;

        redis.opsForHash().put(key, "email", email);
        redis.opsForHash().put(key, "otp", otp);
        redis.opsForHash().put(key, "status", "PENDING");
        redis.opsForHash().put(key, "type", type);
        redis.expire(key, Duration.ofMinutes(5)); // ⏱ OTP valid 5 min

        log.debug("sendOtp - redis key={} otp={} (stored)", key, otp);

        // send via SMTP wrapper
        try {
            smtpService.sendOtp(email, otp);
            log.info("sendOtp - OTP sent via smtp for email={}", email);
        } catch (Exception e) {
            log.error("sendOtp - smtp send failed for email={}: {}", email, e.getMessage(), e);
            return new Response<>(ResponseStatus.SERVER_ERROR, "Failed to send OTP");
        }

        return new Response<>(ResponseStatus.SUCCESS, "OTP sent successfully", Map.of("sessionId", sessionId));
    }

    public Response<Void> verifyOtp(String sessionId, String otp) {
        log.debug("verifyOtp called for sessionId={}, otpPresent={}", sessionId, otp != null);
        String key = "OTP_SESSION:" + sessionId;
        String storedOtp = (String) redis.opsForHash().get(key, "otp");

        if (storedOtp == null || !storedOtp.equals(otp)) {
            log.warn("verifyOtp - invalid/expired otp for sessionId={}", sessionId);
            throw new IllegalArgumentException("Invalid or expired OTP");
        }

        redis.opsForHash().put(key, "status", "VERIFIED");
        redis.expire(key, Duration.ofMinutes(10));
        log.debug("verifyOtp - session verified and TTL refreshed for key={}", key);
        return new Response<>(ResponseStatus.SUCCESS, "OTP verified successfully");
    }

    public String getVerifiedEmail(String sessionId) {
        String key = "OTP_SESSION:" + sessionId;
        String status = (String) redis.opsForHash().get(key, "status");
        String email = (String) redis.opsForHash().get(key, "email");

        log.debug("getVerifiedEmail - sessionId={} status={} email={}", sessionId, status, email);

        if (status == null || !"VERIFIED".equals(status)) {
            log.warn("getVerifiedEmail - session not verified or expired for sessionId={}", sessionId);
            throw new IllegalArgumentException("Session expired or OTP not verified");
        }
        return email;
    }

    public Response<Map<String, String>> reSendOtp(String email, String type) {
        log.debug("sendOtp called: email={}, type={}", email, type);

        if ("RESET".equals(type) && userRepository.findByEmail(email).isEmpty()) {
            log.warn("sendOtp RESET - email not registered: {}", email);
            return new Response<>(ResponseStatus.NOT_FOUND, "Email not registered.");
        }

        String otp = String.valueOf(new Random().nextInt(900000) + 100000);
        String sessionId = sessionUtil.generateSessionId(email, type);

        String key = "OTP_SESSION:" + sessionId;

        redis.opsForHash().put(key, "email", email);
        redis.opsForHash().put(key, "otp", otp);
        redis.opsForHash().put(key, "status", "PENDING");
        redis.opsForHash().put(key, "type", type);
        redis.expire(key, Duration.ofMinutes(10)); // reset OTP valid 10 min

        log.debug("sendOtp - redis key={} otp={} (stored)", key, otp);

        try {
            smtpService.sendResetOtp(email, otp); // custom email content for reset
            log.info("sendOtp - RESET OTP sent via SMTP for email={}", email);
        } catch (Exception e) {
            log.error("sendOtp - SMTP send failed for email={}: {}", email, e.getMessage(), e);
            return new Response<>(ResponseStatus.SERVER_ERROR, "Failed to send OTP");
        }

        return new Response<>(ResponseStatus.SUCCESS, "OTP sent successfully", Map.of("sessionId", sessionId));
    }

}




//package com.authservice.service;
//
//import java.time.Duration;
//import java.util.HashMap;
//import java.util.Map;
//import java.util.Random;
//import java.util.UUID;
//
//import org.springframework.data.redis.core.RedisTemplate;
//import org.springframework.mail.SimpleMailMessage;
//import org.springframework.mail.javamail.JavaMailSender;
//import org.springframework.stereotype.Service;
//
//import com.authservice.dto.Response;
//import com.authservice.dto.ResponseStatus;
//import com.authservice.repository.UserRepository;
//import com.authservice.util.SessionUtil;
//
//@Service
//public class EmailOtpService {
//
//    private final RedisTemplate<String, String> redis;
//    private final SmptService smptService;
//    private final SessionUtil sessionUtil;
//    private final UserRepository userRepository;
//    private final JavaMailSender mailSender;
//
//
//    public EmailOtpService(RedisTemplate<String, String> redis, SmptService smptService,SessionUtil sessionUtil,UserRepository userRepository,JavaMailSender mailSender) {
//        this.redis = redis;
//        this.smptService = smptService;
//        this.sessionUtil = sessionUtil;
//        this.userRepository = userRepository;
//		this.mailSender = mailSender;
//    }
//
//    private static final long OTP_EXPIRY_SECONDS = 300; // 5 min
//
//    
//    public Response<Map<String, String>> sendOtp(String email, String type) {
//    	if ("REGISTER".equals(type)) {
//            if (userRepository.findByEmail(email).isPresent()) {
//                return new Response<>(ResponseStatus.CONFLICT, "Email already registered. Please login.");
//            }
//        } else if ("LOGIN".equals(type)) {
//            if (userRepository.findByEmail(email).isEmpty()) {
//                return new Response<>(ResponseStatus.NOT_FOUND, "Email not registered. Please signup.");
//            }
//        }
//
//        String otp = String.valueOf(new Random().nextInt(900000) + 100000);
//        String sessionId = sessionUtil.generateSessionId(email, type);
//
//        String key = "OTP_SESSION:" + sessionId;
//
//        redis.opsForHash().put(key, "email", email);
//        redis.opsForHash().put(key, "otp", otp);
//        redis.opsForHash().put(key, "status", "PENDING");
//        redis.opsForHash().put(key, "type", type);
//        redis.expire(key, Duration.ofMinutes(5)); // ⏱ OTP valid 5 min
//
//        smptService.sendOtp(email, otp);
//
//        return new Response<>(ResponseStatus.SUCCESS, "OTP sent successfully",
//                Map.of("sessionId", sessionId));
//    }
//
//    public Response<Void> verifyOtp(String sessionId, String otp) {
//        String key = "OTP_SESSION:" + sessionId;
//        String storedOtp = (String) redis.opsForHash().get(key, "otp");
//
//        if (storedOtp == null || !storedOtp.equals(otp)) {
//            throw new IllegalArgumentException("Invalid or expired OTP");
//        }
//
//        redis.opsForHash().put(key, "status", "VERIFIED");
//        redis.expire(key, Duration.ofMinutes(10));
//        
////        redis.delete(key);
//        return new Response<>(ResponseStatus.SUCCESS, "OTP verified successfully");
//    }
//    
//    public String getVerifiedEmail(String sessionId) {
//        String key = "OTP_SESSION:" + sessionId;
//        String status = (String) redis.opsForHash().get(key, "status");
//        String email = (String) redis.opsForHash().get(key, "email");
//
//        if (status == null || !"VERIFIED".equals(status)) {
//            throw new IllegalArgumentException("Session expired or OTP not verified");
//        }
//        return email;
//    }
//    
//    public Response<Map<String, String>> resetOtp(String email, String purpose) {
//        String otp = String.valueOf((int)(Math.random() * 900000) + 100000);
//        String sessionId = UUID.randomUUID().toString();
//
//        String key = "OTP_SESSION:" + sessionId;
//        redis.opsForHash().put(key, "otp", otp);
//        redis.opsForHash().put(key, "email", email);
//        redis.opsForHash().put(key, "purpose", purpose);
//        redis.expire(key, Duration.ofSeconds(OTP_EXPIRY_SECONDS));
//
//        // send OTP via email
//        try {
//            SimpleMailMessage msg = new SimpleMailMessage();
//            msg.setTo(email);
//            msg.setSubject("Your OTP for " + purpose);
//            msg.setText("Your OTP is: " + otp + " (valid for 5 minutes).");
//            mailSender.send(msg);
//        } catch (Exception e) {
//            return new Response<>(ResponseStatus.SERVER_ERROR, "Failed to send email: " + e.getMessage());
//        }
//
//        Map<String, String> data = new HashMap<>();
//        data.put("sessionId", sessionId);
//
//        return new Response<>(ResponseStatus.SUCCESS, "OTP sent for " + purpose, data);
//    }
//}
//
