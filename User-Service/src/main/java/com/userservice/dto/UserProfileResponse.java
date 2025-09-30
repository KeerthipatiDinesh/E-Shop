package com.userservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserProfileResponse {
    private Long id;       // auth user id
    private String name;
    private String email;
    private String mobile;
    private String role;

    // profile service fields
    private String gender;
    private String dob;
    private String preferences;

    // default address fields
    private String address;
    private String city;
    private String state;
    private String pincode;
    private String altMobile;
}
