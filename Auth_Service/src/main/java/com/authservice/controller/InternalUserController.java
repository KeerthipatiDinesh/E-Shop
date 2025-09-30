package com.authservice.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.authservice.dto.Response;
import com.authservice.dto.ResponseStatus;
import com.authservice.entity.User;
import com.authservice.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/auth/internal/users")
@RequiredArgsConstructor
public class InternalUserController {

    private final UserRepository userRepository;

    
    
    @GetMapping("/{id}")
    public Response<User> getUserById(@PathVariable Long id,
                                      @RequestHeader("X-Internal-Secret") String secret) {
        return userRepository.findById(id)
                .map(u -> new Response<>(ResponseStatus.SUCCESS, "User found", u))
                .orElse(new Response<>(ResponseStatus.NOT_FOUND, "User not found"));
    }

    
//    @GetMapping("/{id}")
//    public UserProfileResponse getUser(@PathVariable Long id,
//                                       @RequestHeader("X-Internal-Secret") String secret) {
//        // validate secret or service-token here
//        // return object shape matching com.userservice.dto.UserProfileResponse fields:
//        return userRepository.findById(id)
//            .map(user -> UserProfileResponse.builder()
//                .id(user.getId())
//                .name(user.getName())
//                .email(user.getEmail())
//                .mobile(user.getMobile())
//                .role(user.getRole().name())
//                .build())
//            .orElse(null);
//    }
}

