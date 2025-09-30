package com.authservice.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.authservice.dto.Response;
import com.authservice.dto.ResponseStatus;
import com.authservice.dto.UserResponse;
import com.authservice.entity.User;
import com.authservice.service.UserService;


@RestController
@RequestMapping("/auth")
public class UserController {

	 private final UserService userService;
	    

	    public UserController(UserService userService) {
	        this.userService = userService;
	       
	    }
	
	    
	    @GetMapping("/me")
	    public ResponseEntity<Response<UserResponse>> getCurrentUser(@RequestHeader("X-User-Id") String userId) {
	        User user = userService.findById(Long.parseLong(userId));
	        UserResponse dto = UserResponse.builder()
	                .id(user.getId())
	                .name(user.getName())
	                .email(user.getEmail())
	                .role(user.getRole())
	                .build();
	        Response<UserResponse> response = new Response<>(ResponseStatus.SUCCESS, "User fetched successfully", dto);
	        return ResponseEntity.status(response.getCode()).body(response);
	    }
	    
//	@GetMapping("/me")
//	public Response<UserResponse> getCurrentUser(@RequestHeader("X-User-Id") String userId) {
//	    try {
//	        User user = userService.findById(Long.parseLong(userId));
//	        UserResponse dto = UserResponse.builder()
//	                .id(user.getId())
//	                .name(user.getName())
//	                .email(user.getEmail())
//	                .role(user.getRole())
////	                .phone(user.getPhone())
////	                .address(user.getAddress())
//	                .build();
//	        return new Response<>(ResponseStatus.SUCCESS, "User fetched successfully", dto);
//	    } catch (Exception e) {
//	        return new Response<>(ResponseStatus.NOT_FOUND, "User not found");
//	    }
//	}

}
