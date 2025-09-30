package com.userservice.controller;

import java.util.List;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.userservice.dto.Response;
import com.userservice.dto.WishlistItemResponse;
import com.userservice.service.WishlistService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/users/me/wishlist")
@RequiredArgsConstructor
public class WishlistController {

    private final WishlistService wishlistService;

    @PostMapping("/{productId}")
    public Response<Void> add(@RequestHeader("X-User-Id") Long userId,
                              @PathVariable Long productId) {
        return wishlistService.addToWishlist(userId, productId);
    }

    @GetMapping
    public Response<List<WishlistItemResponse>> get(@RequestHeader("X-User-Id") Long userId) {
        return wishlistService.getWishlist(userId);
    }

    @DeleteMapping("/{productId}")
    public Response<Void> removeFromWishlist(@RequestHeader("X-User-Id") Long userId,
                                             @PathVariable Long productId) {
        return wishlistService.removeFromWishlist(userId, productId);
    }

}
