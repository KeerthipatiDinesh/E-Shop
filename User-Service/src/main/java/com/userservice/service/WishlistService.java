package com.userservice.service;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.userservice.client.ProductClient;
import com.userservice.dto.ProductResponse;
import com.userservice.dto.Response;
import com.userservice.dto.ResponseStatus;
import com.userservice.dto.WishlistItemResponse;
import com.userservice.entity.Wishlist;
import com.userservice.repository.WishlistRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class WishlistService {

    private final WishlistRepository repo;
    private final ProductClient productClient;

    @Transactional
    public Response<Void> addToWishlist(Long userId, Long productId) {
        // 1. Check if already in wishlist
        if (repo.existsByUserIdAndProductId(userId, productId)) {
            return new Response<>(ResponseStatus.CONFLICT, "Product already in wishlist");
        }

        // 2. Validate product from Product Service
        Response<ProductResponse> productResp = productClient.getProductById(productId);
        ProductResponse product = (productResp != null ? productResp.getData() : null);

        if (product == null) {
            return new Response<>(ResponseStatus.NOT_FOUND, "Product not found in catalog");
        }

        if (product.getStock() <= 0) {
            return new Response<>(ResponseStatus.BAD_REQUEST, "Product is out of stock, cannot add to wishlist");
        }

        // 3. Save wishlist entry
        Wishlist w = new Wishlist();
        w.setUserId(userId);
        w.setProductId(productId);
        w.setCreatedAt(Instant.now());
        repo.save(w);

        return new Response<>(ResponseStatus.CREATED, "Product added to wishlist");
    }


    public Response<List<WishlistItemResponse>> getWishlist(Long userId) {
        List<Wishlist> wishlist = repo.findByUserId(userId);

        List<WishlistItemResponse> items = wishlist.stream().map(w -> {
            Response<ProductResponse> productResp = productClient.getProductById(w.getProductId());

            ProductResponse product = null;
            if (productResp != null && productResp.getData() != null) {
                product = productResp.getData();
            }

            return new WishlistItemResponse(
                    w.getProductId(),
                    product != null ? product.getName() : null,
                    product != null ? product.getDescription() : null,
                    product != null ? product.getPrice() : null,
                    product != null ? product.getStock() : 0,
                    product != null ? product.getImageUrl() : null,
                    product != null ? product.getCategoryName() : null,
                    w.getCreatedAt(),
                    product != null && product.getStock() > 0
            );
        }).toList();

        return new Response<>(ResponseStatus.SUCCESS, "Wishlist fetched", items);
    }

    @Transactional
    public Response<Void> removeFromWishlist(Long userId, Long productId) {
        Optional<Wishlist> wishlistOpt = repo.findByUserIdAndProductId(userId, productId);

        if (wishlistOpt.isPresent()) {
            Wishlist wishlist = wishlistOpt.get();
            if (wishlist.getUserId().equals(userId)) {
                repo.delete(wishlist); // ✅ transactional delete
            }
        }

        // Always return success, even if not found
        return new Response<>(ResponseStatus.SUCCESS, "Product removed from wishlist");
    }

}
