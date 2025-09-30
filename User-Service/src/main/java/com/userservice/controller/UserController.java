package com.userservice.controller;


import com.userservice.dto.AuthUserResponse;
import com.userservice.dto.Response;
import com.userservice.dto.UserProfileResponse;
import com.userservice.entity.UserProfile;
import com.userservice.entity.Address;
import com.userservice.service.UserProfileService;
import com.userservice.service.AddressService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserController {

    private final UserProfileService profileService;
    private final AddressService addressService;

    @GetMapping("/me")
    public Response<AuthUserResponse> getProfile(@RequestHeader("X-User-Id") Long userId) {
        return profileService.getMergedProfile(userId);
    }

    @PutMapping("/me")
    public Response<UserProfile> updateProfile(@RequestHeader("X-User-Id") Long userId,
                                               @RequestBody UserProfile updates) {
        return profileService.updateProfile(userId, updates);
    }

    @GetMapping("/me/addresses")
    public Response<List<Address>> getAddresses(@RequestHeader("X-User-Id") Long userId) {
        return addressService.getAddresses(userId);
    }

    @PostMapping("/me/addresses")
    public Response<Address> addAddress(@RequestHeader("X-User-Id") Long userId,
                                        @RequestBody Address addr) {
        return addressService.addAddress(userId, addr);
    }

    @PutMapping("/me/addresses/{id}")
    public Response<Address> updateAddress(@RequestHeader("X-User-Id") Long userId,
                                           @PathVariable Long id,
                                           @RequestBody Address updates) {
        updates.setId(id);
        return addressService.updateAddress(userId, updates);
    }

    @DeleteMapping("/me/addresses/{id}")
    public Response<Void> deleteAddress(@RequestHeader("X-User-Id") Long userId,
                                        @PathVariable Long id) {
        return addressService.deleteAddress(userId, id);
    }
}

