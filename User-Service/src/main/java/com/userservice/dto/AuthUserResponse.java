package com.userservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)   // <-- add this
public class AuthUserResponse {
    private Long id;
    private String email;
    private String mobile;
    private String name;
    private String role;
    

    // Extra profile fields (from UserService DB)
    private String gender;
    private String dob;
    private String preferences;

    // Default address info
    private String city;
    private String state;
    private String pincode;
//    private String altMobile; // optional additional mobile for delivery
}
