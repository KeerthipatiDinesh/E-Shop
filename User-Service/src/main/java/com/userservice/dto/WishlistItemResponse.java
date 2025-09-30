package com.userservice.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class WishlistItemResponse {
    private Long productId;
    private String name;
    private String description;
    private Double price;
    private int stock;
    private String imageUrl;
    private String categoryName;

    private Instant addedAt;   // when added to wishlist
    private boolean isAvailable; // true if stock > 0
}
