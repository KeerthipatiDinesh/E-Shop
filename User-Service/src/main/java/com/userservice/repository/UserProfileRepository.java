package com.userservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.userservice.entity.UserProfile;

public interface UserProfileRepository extends JpaRepository<UserProfile, Long>{

}
