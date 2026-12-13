package com.apiforge.backend.repository;

import com.apiforge.backend.entity.ApiUser;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ApiUserRepository extends JpaRepository<ApiUser, Long> {
    Optional<ApiUser> findByEmail(String email);
    boolean existsByEmail(String email);
}
