package com.userservice.service;

import java.util.Map;

import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.userservice.client.AuthClient;
import com.userservice.dto.AuthUserResponse;
import com.userservice.dto.Response;
import com.userservice.dto.ResponseStatus;
import com.userservice.entity.Address;
import com.userservice.entity.UserProfile;
import com.userservice.repository.AddressRepository;
import com.userservice.repository.UserProfileRepository;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
@RequiredArgsConstructor
public class UserProfileService {

    private static final Logger log = LoggerFactory.getLogger(UserProfileService.class);

    private final UserProfileRepository profileRepo;
    private final AddressRepository addressRepo;
    private final AuthClient authClient;
    private final RedisTemplate<String, String> redis;
    private final ObjectMapper objectMapper;

    private static final String USER_PROFILE_KEY = "userProfile:";

    public Response<AuthUserResponse> getMergedProfile(Long userId) {
        String key = USER_PROFILE_KEY + userId;
        log.debug("getMergedProfile called for userId={} cacheKey={}", userId, key);

        try {
            // 1. Check cache
            String cached = redis.opsForValue().get(key);
            if (cached != null) {
                log.debug("Cache hit for key={}", key);
                AuthUserResponse authData = objectMapper.readValue(cached, AuthUserResponse.class);
                return new Response<>(ResponseStatus.SUCCESS, "User profile fetched (cache)", authData);
            } else {
                log.debug("Cache miss for key={}", key);
            }

            // 2. Call Auth service
            Map<String, Object> raw = authClient.getUserByIdRaw(userId);
            Integer code = (Integer) raw.get("code");
            log.debug("AuthClient returned code={} for userId={}", code, userId);

            if (code == null || code != 200) {
                log.warn("User not found in AuthService for userId={}", userId);
                return new Response<>(ResponseStatus.NOT_FOUND, "User not found in AuthService");
            }

            AuthUserResponse authData = objectMapper.convertValue(raw.get("data"), AuthUserResponse.class);

            // 3. Enrich with profile info from UserService DB
            profileRepo.findById(userId).ifPresent(p -> {
                authData.setDob(p.getDob());
                authData.setGender(p.getGender());
                authData.setPreferences(p.getPreferences());
                log.debug("Enriched authData with UserProfile for userId={}", userId);
            });

            // 4. Enrich with default address
            Address def = addressRepo.findByUserIdAndDefaultAddressTrue(userId);
            if (def != null) {
                authData.setCity(def.getCity());
                authData.setState(def.getState());
                authData.setPincode(def.getPincode());
//                authData.setAltMobile(def.getAltMobile());
                log.debug("Enriched authData with default Address for userId={}", userId);
            }

            // 5. Store in Redis
            String jsonStr = objectMapper.writeValueAsString(authData);
            redis.opsForValue().set(key, jsonStr);
            log.debug("Stored merged profile in Redis key={} length={}", key, jsonStr.length());

            return new Response<>(ResponseStatus.SUCCESS, "User profile fetched (db)", authData);

        } catch (Exception e) {
            log.error("Error in getMergedProfile for userId={}: {}", userId, e.getMessage(), e);
            return new Response<>(ResponseStatus.SERVER_ERROR, "Cache error: " + e.getMessage());
        }
    }

    public Response<UserProfile> updateProfile(Long userId, UserProfile updates) {
        log.debug("updateProfile called for userId={} updates={}", userId, updates);

        UserProfile existing = profileRepo.findById(userId).orElse(new UserProfile());
        existing.setUserId(userId);
        existing.setDob(updates.getDob());
        existing.setGender(updates.getGender());
        existing.setPreferences(updates.getPreferences());

        profileRepo.save(existing);
        log.debug("Saved UserProfile to DB for userId={}", userId);

        // clear cache
        redis.delete(USER_PROFILE_KEY + userId);
        log.debug("Cleared Redis cache for key={}", USER_PROFILE_KEY + userId);

        return new Response<>(ResponseStatus.SUCCESS, "Profile updated", existing);
    }
}



//package com.userservice.service;
//
//import java.util.Map;
//
//import org.springframework.data.redis.core.RedisTemplate;
//import org.springframework.stereotype.Service;
//
//import com.fasterxml.jackson.databind.ObjectMapper;
//import com.userservice.client.AuthClient;
//import com.userservice.dto.AuthUserResponse;
//import com.userservice.dto.Response;
//import com.userservice.dto.ResponseStatus;
//import com.userservice.entity.Address;
//import com.userservice.entity.UserProfile;
//import com.userservice.repository.AddressRepository;
//import com.userservice.repository.UserProfileRepository;
//
//import lombok.RequiredArgsConstructor;
//@Service
//@RequiredArgsConstructor
//public class UserProfileService {
//
//    private final UserProfileRepository profileRepo;
//    private final AddressRepository addressRepo;
//    private final AuthClient authClient;
//    private final RedisTemplate<String, String> redis;
//    private final ObjectMapper objectMapper;
//
//    private static final String USER_PROFILE_KEY = "userProfile:";
//
//    public Response<AuthUserResponse> getMergedProfile(Long userId) {
//        String key = USER_PROFILE_KEY + userId;
//        try {
//            // 1. Check cache
//            String cached = redis.opsForValue().get(key);
//            if (cached != null) {
//                AuthUserResponse authData = objectMapper.readValue(cached, AuthUserResponse.class);
//                return new Response<>(ResponseStatus.SUCCESS, "User profile fetched (cache)", authData);
//            }
//
//            // 2. Call Auth service
//            Map<String, Object> raw = authClient.getUserByIdRaw(userId);
//            Integer code = (Integer) raw.get("code");
//            if (code == null || code != 200) {
//                return new Response<>(ResponseStatus.NOT_FOUND, "User not found in AuthService");
//            }
//
//            AuthUserResponse authData = objectMapper.convertValue(raw.get("data"), AuthUserResponse.class);
//
//            // 3. Enrich with profile info from UserService DB
//            profileRepo.findById(userId).ifPresent(p -> {
//                authData.setDob(p.getDob());
//                authData.setGender(p.getGender());
//                authData.setPreferences(p.getPreferences());
//            });
//
//            // 4. Enrich with default address
//            Address def = addressRepo.findByUserIdAndDefaultAddressTrue(userId);
//            if (def != null) {
//                authData.setCity(def.getCity());
//                authData.setState(def.getState());
//                authData.setPincode(def.getPincode());
////                authData.setAltMobile(def.getAltMobile());
//            }
//
//            // 5. Store in Redis (clean JSON string)
//            redis.opsForValue().set(key, objectMapper.writeValueAsString(authData));
//
//            return new Response<>(ResponseStatus.SUCCESS, "User profile fetched (db)", authData);
//
//        } catch (Exception e) {
//            return new Response<>(ResponseStatus.SERVER_ERROR, "Cache error: " + e.getMessage());
//        }
//    }
//
//    public Response<UserProfile> updateProfile(Long userId, UserProfile updates) {
//        UserProfile existing = profileRepo.findById(userId).orElse(new UserProfile());
//        existing.setUserId(userId);
//        existing.setDob(updates.getDob());
//        existing.setGender(updates.getGender());
//        existing.setPreferences(updates.getPreferences());
//        profileRepo.save(existing);
//
//        // clear cache
//        redis.delete(USER_PROFILE_KEY + userId);
//
//        return new Response<>(ResponseStatus.SUCCESS, "Profile updated", existing);
//    }
//}