package com.userservice.service;



import java.util.List;

import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.userservice.dto.Response;
import com.userservice.dto.ResponseStatus;
import com.userservice.entity.Address;
import com.userservice.repository.AddressRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AddressService {

    private final AddressRepository repo;
    private final RedisTemplate<String, String> redis;

    private static final String USER_PROFILE_KEY = "userProfile:";

    public Response<List<Address>> getAddresses(Long userId) {
        return new Response<>(ResponseStatus.SUCCESS, "Addresses fetched", repo.findByUserId(userId));
    }

    @Transactional
    public Response<Address> addAddress(Long userId, Address address) {
        address.setUserId(userId);
        if (address.isDefaultAddress()) {
            repo.clearDefaultForUser(userId);
        }
        Address saved = repo.save(address);

        // clear cache
        redis.delete(USER_PROFILE_KEY + userId);

        return new Response<>(ResponseStatus.CREATED, "Address added", saved);
    }

    @Transactional
    public Response<Address> updateAddress(Long userId, Address updates) {
        Address addr = repo.findById(updates.getId())
                .orElseThrow(() -> new IllegalArgumentException("Address not found"));

        if (!addr.getUserId().equals(userId)) {
            throw new IllegalArgumentException("Unauthorized update");
        }

        if (updates.isDefaultAddress()) repo.clearDefaultForUser(userId);

        addr.setType(updates.getType());
        addr.setLine1(updates.getLine1());
        addr.setLine2(updates.getLine2());
        addr.setCity(updates.getCity());
        addr.setState(updates.getState());
        addr.setPincode(updates.getPincode());
        addr.setLandmark(updates.getLandmark());
        addr.setContactName(updates.getContactName());
        addr.setContactPhone(updates.getContactPhone());
        addr.setDefaultAddress(updates.isDefaultAddress());
        addr.setUpdatedAt(java.time.Instant.now());

        Address saved = repo.save(addr);

        // clear cache
        redis.delete(USER_PROFILE_KEY + userId);

        return new Response<>(ResponseStatus.SUCCESS, "Address updated", saved);
    }

    @Transactional
    public Response<Void> deleteAddress(Long userId, Long addressId) {
        Address addr = repo.findById(addressId)
                .orElseThrow(() -> new IllegalArgumentException("Address not found"));
        if (!addr.getUserId().equals(userId)) {
            throw new IllegalArgumentException("Unauthorized delete");
        }
        repo.deleteById(addressId);

        // clear cache
        redis.delete(USER_PROFILE_KEY + userId);

        return new Response<>(ResponseStatus.SUCCESS, "Address deleted", null);
    }
}