package com.apiforge.backend.repository;

import com.apiforge.backend.entity.ApiRequest;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ApiRequestRepository extends JpaRepository<ApiRequest, Long> {
}
