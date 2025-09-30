package com.authservice.dto;

import com.authservice.entity.Role;

import lombok.Data;

@Data
public class RegisterRequest {
	private String name;
    private String email;
    private String password;
    private Role role; // optional
    private String mobile;
    private String sessionId;

}