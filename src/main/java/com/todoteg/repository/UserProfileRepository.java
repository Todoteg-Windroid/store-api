package com.todoteg.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.todoteg.model.UserProfile;

public interface UserProfileRepository extends JpaRepository<UserProfile, Long> {
    Optional<UserProfile> findByEmail(String email);
    Boolean existsByEmail(String email);
    Boolean existsByPhoneNumber(String phoneNumber);
}
