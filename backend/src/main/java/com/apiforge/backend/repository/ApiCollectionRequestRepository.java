package com.apiforge.backend.repository;

import com.apiforge.backend.entity.ApiCollectionRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;

public interface ApiCollectionRequestRepository extends JpaRepository<ApiCollectionRequest, Long> {
    @EntityGraph(attributePaths = "request")
    List<ApiCollectionRequest> findAllByCollection_IdOrderByPositionAsc(Long collectionId);
    Optional<ApiCollectionRequest> findByCollection_IdAndRequest_Id(Long collectionId, Long requestId);
    boolean existsByCollection_IdAndRequest_Id(Long collectionId, Long requestId);
    void deleteAllByCollection_Id(Long collectionId);
    void deleteAllByRequest_Id(Long requestId);
}
