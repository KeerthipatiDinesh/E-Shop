package com.authservice.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.authservice.dto.Response;
import com.authservice.service.ForgotPasswordService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/auth/forgot-password")
@RequiredArgsConstructor
public class ForgotPasswordController {

    private final ForgotPasswordService forgotPasswordService;

    @PostMapping("/send-otp")
    public ResponseEntity<Response<Map<String, String>>> sendResetOtp(@RequestBody Map<String, String> req) {
    	 String email = req.get("email");
         Response<Map<String, String>> response = forgotPasswordService.sendResetOtp(email);
         return ResponseEntity.status(response.getCode()).body(response);
     }

     // Step 2: Verify OTP & reset password
     @PostMapping("/verify")
     public ResponseEntity<Response<Void>> verifyAndReset(@RequestBody Map<String, String> req) {
         String sessionId = req.get("sessionId");
         String otp = req.get("otp");
         String newPassword = req.get("newPassword");

         Response<Void> response = forgotPasswordService.verifyOtpAndReset(sessionId, otp, newPassword);
         return ResponseEntity.status(response.getCode()).body(response);
     }
}

