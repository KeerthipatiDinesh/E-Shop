package com.authservice.controller;


import java.util.Map;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.authservice.dto.Response;
import com.authservice.dto.ResponseStatus;
import com.authservice.service.SessionService;


@RestController
@RequestMapping("/auth")
public class SessionController {
	 private final SessionService sessionService;

	    public SessionController(SessionService sessionService) {
	        this.sessionService = sessionService;
	    }

	    @PostMapping("/refresh")
	    public ResponseEntity<Response<Map<String, String>>> refresh(@RequestBody Map<String, String> req) {
	        Response<Map<String, String>> response = sessionService.refreshAccessToken(req.get("refreshToken"));
	        return ResponseEntity.status(response.getCode()).body(response);
	    }

	    @PostMapping("/logout")
	    public ResponseEntity<Response<Void>> logout(
	            @RequestBody Map<String, String> req,
	            @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader) {

	        String sessionId = req.get("sessionId");
	        String refreshToken = req.get("refreshToken");
	        String userIdStr = req.get("userId");
	        Long userId = (userIdStr != null) ? Long.parseLong(userIdStr) : null;

	        // ✅ Extract token from header
	        String token = null;
	        if (authHeader != null && authHeader.startsWith("Bearer ")) {
	            token = authHeader.substring(7);
	        }

	        sessionService.logout(sessionId, refreshToken, userId, token);

	        Response<Void> response = new Response<>(ResponseStatus.SUCCESS, "Logged out successfully");
	        return ResponseEntity.status(response.getCode()).body(response);
	    }



	    
//	    @PostMapping("/logout")
//	    public ResponseEntity<Response<Void>> logout(@RequestBody Map<String, String> req) {
//	        sessionService.logout(req.get("sessionId"), req.get("refreshToken"));
//	        Response<Void> response = new Response<>(ResponseStatus.SUCCESS, "Logged out successfully");
//	        return ResponseEntity.status(response.getCode()).body(response);
//	    }
	    
//	    @PostMapping("/refresh")
//	    public Response<Map<String, String>> refresh(@RequestBody Map<String, String> req) {
//	        try {
//	          
//	            return sessionService.refreshAccessToken(req.get("refreshToken"));
//	        } catch (IllegalArgumentException ex) {
//	            return new Response<>(ResponseStatus.BAD_REQUEST, ex.getMessage());
//	        } catch (Exception e) {
//	            return new Response<>(ResponseStatus.SERVER_ERROR, "Unexpected error: " + e.getMessage());
//	        }
//	    }
//
//	    @PostMapping("/logout")
//	    public Response<Void> logout(@RequestBody Map<String, String> req) {
//	        try {
//	         
//	            sessionService.logout(req.get("sessionId"), req.get("refreshToken"));
//	            return new Response<>(ResponseStatus.SUCCESS, "Logged out successfully");
//	        } catch (Exception e) {
//	            return new Response<>(ResponseStatus.SERVER_ERROR, "Unexpected error: " + e.getMessage());
//	        }
//	    }
}