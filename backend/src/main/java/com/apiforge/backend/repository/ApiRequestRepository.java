package com.apiforge.backend.repository;

import com.apiforge.backend.entity.ApiRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;

public interface ApiRequestRepository extends JpaRepository<ApiRequest, Long> {
    @EntityGraph(attributePaths = "assertions")
    List<ApiRequest> findAllByOwner_IdOrderByUpdatedAtDesc(Long ownerId);
    @EntityGraph(attributePaths = "assertions")
    Optional<ApiRequest> findByIdAndOwner_Id(Long id, Long ownerId);
    boolean existsByIdAndOwner_Id(Long id, Long ownerId);
}
