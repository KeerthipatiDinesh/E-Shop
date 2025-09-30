package com.authservice.controller;



import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.authservice.dto.Response;
import com.authservice.service.LoginService;

@RestController
@RequestMapping("/auth/login")
public class LoginController {

    private final LoginService loginService;
    public LoginController(LoginService loginService) {
        this.loginService = loginService;
    }

    
    @PostMapping("/send-otp")
    public ResponseEntity<Response<Map<String, String>>> sendLoginOtp(@RequestBody Map<String, String> req) {
        Response<Map<String, String>> response = loginService.sendLoginOtp(req.get("email"));
        return ResponseEntity.status(response.getCode()).body(response);
    }

    @PostMapping("/verify")
    public ResponseEntity<Response<Map<String, Object>>> verify(@RequestBody Map<String, String> req) {
        Response<Map<String, Object>> response = loginService.verifyOtpAndPassword(
                req.get("sessionId"), req.get("otp"), req.get("password"));
        return ResponseEntity.status(response.getCode()).body(response);
    }
    
    
//    @PostMapping("/send-otp")
//    public Response<Map<String, String>> sendLoginOtp(@RequestBody Map<String, String> req) {
//        try {
//            return loginService.sendLoginOtp(req.get("email"));
//        } catch (Exception e) {
//            return new Response<>(ResponseStatus.SERVER_ERROR, "Unexpected error: " + e.getMessage());
//        }
//    }
//
//    @PostMapping("/verify")
//    public Response<Map<String, Object>> verify(@RequestBody Map<String, String> req) {
//        try {
//            return loginService.verifyOtpAndPassword(
//                    req.get("sessionId"),
//                    req.get("otp"),
//                    req.get("password")
//            );
//        } catch (IllegalArgumentException ex) {
//            return new Response<>(ResponseStatus.BAD_REQUEST, ex.getMessage());
//        } catch (Exception e) {
//            return new Response<>(ResponseStatus.SERVER_ERROR, "Unexpected error: " + e.getMessage());
//        }
//    }
}

