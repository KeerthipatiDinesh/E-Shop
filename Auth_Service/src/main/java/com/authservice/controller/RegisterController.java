package com.authservice.controller;


import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.authservice.dto.RegisterRequest;
import com.authservice.dto.Response;
import com.authservice.service.EmailOtpService;
import com.authservice.service.RegistrationService;

@RestController
@RequestMapping("/auth/register")
public class RegisterController {

    private final EmailOtpService otpService;
    private final RegistrationService registrationService;

    public RegisterController(EmailOtpService otpService, RegistrationService registrationService) {
        this.otpService = otpService;
        this.registrationService = registrationService;
    }

    @PostMapping("/send-otp")
    public ResponseEntity<Response<Map<String, String>>> sendRegisterOtp(@RequestBody Map<String, String> req) {
        Response<Map<String, String>> response = otpService.sendOtp(req.get("email"), "REGISTER");
        return ResponseEntity.status(response.getCode()).body(response);
    }

    @PostMapping("/verify-otp")
    public ResponseEntity<Response<Void>> verifyOtp(@RequestBody Map<String, String> req) {
        Response<Void> response = otpService.verifyOtp(req.get("sessionId"), req.get("otp"));
        return ResponseEntity.status(response.getCode()).body(response);
    }

    @PostMapping("/complete")
    public ResponseEntity<Response<Map<String, Object>>> complete(@RequestBody RegisterRequest req) {
        Response<Map<String, Object>> response = registrationService.completeRegistration(req);
        return ResponseEntity.status(response.getCode()).body(response);
    }
    
    
//    @PostMapping("/send-otp")
//    public Response<Map<String, String>> sendRegisterOtp(@RequestBody Map<String, String> req) {
//        try {
//            return otpService.sendOtp(req.get("email"), "REGISTER");
//        } catch (Exception e) {
//            return new Response<>(ResponseStatus.SERVER_ERROR, "Unexpected error: " + e.getMessage());
//        }
//    }
//
//    @PostMapping("/verify-otp")
//    public Response<Void> verifyOtp(@RequestBody Map<String, String> req) {
//        try {
//            return otpService.verifyOtp(req.get("sessionId"), req.get("otp"));
//        } catch (IllegalArgumentException ex) {
//            return new Response<>(ResponseStatus.BAD_REQUEST, ex.getMessage());
//        } catch (Exception e) {
//            return new Response<>(ResponseStatus.SERVER_ERROR, "Unexpected error: " + e.getMessage());
//        }
//    }
//
//    
//    @PostMapping("/complete")
//    public Response<Map<String, Object>> complete(@RequestBody RegisterRequest req) {
//        try {
//            return registrationService.completeRegistration(req);
//        } catch (IllegalArgumentException ex) {
//            return new Response<>(ResponseStatus.BAD_REQUEST, ex.getMessage());
//        } catch (Exception e) {
//            return new Response<>(ResponseStatus.SERVER_ERROR, "Unexpected error: " + e.getMessage());
//        }
//    }

   
}
