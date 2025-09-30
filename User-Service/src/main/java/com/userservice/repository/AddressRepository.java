package com.userservice.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import com.userservice.entity.Address;

public interface AddressRepository extends JpaRepository<Address, Long> {
    List<Address> findByUserId(Long userId);

    Address findByUserIdAndDefaultAddressTrue(Long userId);

    @Modifying
    @Query("update Address a set a.defaultAddress = false where a.userId = ?1")
    void clearDefaultForUser(Long userId);
}