package com.authservice.service;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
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

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ForgotPasswordService {

    private static final Logger log = LoggerFactory.getLogger(ForgotPasswordService.class);

    private final UserRepository userRepository;
    private final RedisTemplate<String, String> redis;
    private final PasswordEncoder encoder;
    private final EmailOtpService emailOtpService;

    public Response<Map<String, String>> sendResetOtp(String email) {
        log.debug("sendResetOtp called for email={}", email);

        Optional<User> userOpt = userRepository.findByEmail(email);
        if (userOpt.isEmpty()) {
            log.warn("sendResetOtp - no account for email={}", email);
            return new Response<>(ResponseStatus.NOT_FOUND, "No account with this email");
        }

        // Delegate to the OTP generation method
        Response<Map<String, String>> resp = emailOtpService.reSendOtp(email, "RESET");
        log.debug("sendResetOtp response for email={} : code={}, message={}",
                email, resp.getCode(), resp.getMessage());
        return resp;
    }


    public Response<Void> verifyOtpAndReset(String sessionId, String otp, String newPassword) {
        log.debug("verifyOtpAndReset called: sessionId={}, otpPresent={}, newPasswordProvided={}",
                sessionId, otp != null, newPassword != null);

        String key = "OTP_SESSION:" + sessionId;
        Object storedOtpObj = redis.opsForHash().get(key, "otp");
        String storedOtp = storedOtpObj == null ? null : storedOtpObj.toString();
        Object emailObj = redis.opsForHash().get(key, "email");
        String email = emailObj == null ? null : emailObj.toString();

        log.debug("Redis RESET key={} storedOtpPresent={} email={}", key, storedOtp != null, email);

        // 1️⃣ Validate OTP
        if (storedOtp == null || !storedOtp.equals(otp)) {
            log.warn("verifyOtpAndReset - invalid or expired OTP for sessionId={}", sessionId);
            return new Response<>(ResponseStatus.BAD_REQUEST, "Invalid or expired OTP");
        }

        // 2️⃣ Get user
        User user = userRepository.findByEmail(email).orElse(null);
        if (user == null) {
            log.warn("verifyOtpAndReset - user not found for email={}", email);
            return new Response<>(ResponseStatus.NOT_FOUND, "User not found");
        }

        // 3️⃣ Check that new password is different from old
        if (encoder.matches(newPassword, user.getPassword())) {
            log.warn("verifyOtpAndReset - new password matches old password for userId={}", user.getId());
            return new Response<>(ResponseStatus.BAD_REQUEST, "New password cannot be the same as the old password");
        }

        // 4️⃣ Save new password
        user.setPassword(encoder.encode(newPassword));
        userRepository.save(user);
        log.info("verifyOtpAndReset - password reset successfully for userId={}", user.getId());

        // 5️⃣ Clean up Redis
        redis.delete(key);
        log.debug("verifyOtpAndReset - deleted reset session key={}", key);

        return new Response<>(ResponseStatus.SUCCESS, "Password reset successfully");
    }

}







//package com.authservice.service;
//
//import java.time.Duration;
//import java.util.HashMap;
//import java.util.Map;
//import java.util.Optional;
//import java.util.Random;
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
//
//import lombok.RequiredArgsConstructor;
//
//@Service
//@RequiredArgsConstructor
//public class ForgotPasswordService {
//
//    private final UserRepository userRepository;
//    private final RedisTemplate<String, String> redis;
//    private final PasswordEncoder encoder;
//    private final EmailOtpService emailOtpService;
//
//    public Response<Map<String, String>> sendResetOtp(String email) {
//    	Optional<User> userOpt = userRepository.findByEmail(email);
//        if (userOpt.isEmpty()) {
//            return new Response<>(ResponseStatus.NOT_FOUND, "No account with this email");
//        }
//
//        String sessionId = UUID.randomUUID().toString();
//        String otp = String.valueOf(new Random().nextInt(900000) + 100000); // 6-digit OTP
//
//        String key = "RESET_SESSION:" + sessionId;
//        redis.opsForHash().put(key, "otp", otp);
//        redis.opsForHash().put(key, "email", email);
//        redis.expire(key, Duration.ofMinutes(10)); // OTP valid for 10 minutes
//
//        // TODO: Integrate email sender here
//        System.out.println("🔐 Forgot Password OTP for " + email + " = " + otp);
//
//        Map<String, String> data = new HashMap<>();
//        data.put("sessionId", sessionId);
//        return new Response<>(ResponseStatus.SUCCESS, "OTP sent to registered email", data);
//    }
//
//    public Response<Void> verifyOtpAndReset(String sessionId, String otp, String newPassword) {
//        String key = "RESET_SESSION:" + sessionId;
//
//        String storedOtp = (String) redis.opsForHash().get(key, "otp");
//        String email = (String) redis.opsForHash().get(key, "email");
//
//        if (storedOtp == null || !storedOtp.equals(otp)) {
//            return new Response<>(ResponseStatus.BAD_REQUEST, "Invalid or expired OTP");
//        }
//
//        User user = userRepository.findByEmail(email).orElse(null);
//        if (user == null) {
//            return new Response<>(ResponseStatus.NOT_FOUND, "User not found");
//        }
//
//        user.setPassword(encoder.encode(newPassword));
//        userRepository.save(user);
//
//        redis.delete(key); // clear reset session after success
//
//        return new Response<>(ResponseStatus.SUCCESS, "Password reset successfully");
//    }
//}
//
