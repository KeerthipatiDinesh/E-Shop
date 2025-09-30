package com.userservice.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.userservice.entity.Wishlist;

public interface WishlistRepository extends JpaRepository<Wishlist, Long> {
	
	 boolean existsByUserIdAndProductId(Long userId, Long productId);
	    List<Wishlist> findByUserId(Long userId);
	    Optional<Wishlist> findByUserIdAndProductId(Long userId, Long productId);
//    List<Wishlist> findByUserId(Long userId);
//    void deleteByUserIdAndProductId(Long userId, Long productId);
//    boolean existsByUserIdAndProductId(Long userId, Long productId);
}
