package com.apiforge.backend.repository;

import com.apiforge.backend.entity.ApiCollection;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ApiCollectionRepository extends JpaRepository<ApiCollection, Long> {
    List<ApiCollection> findAllByOwner_IdOrderByUpdatedAtDesc(Long ownerId);
    Optional<ApiCollection> findByIdAndOwner_Id(Long id, Long ownerId);
}
