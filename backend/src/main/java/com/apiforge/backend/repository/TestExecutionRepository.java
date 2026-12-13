package com.apiforge.backend.repository;

import com.apiforge.backend.entity.TestExecution;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface TestExecutionRepository extends JpaRepository<TestExecution, Long> {
    List<TestExecution> findAllByOwner_IdOrderByExecutedAtDesc(Long ownerId, Pageable pageable);
    List<TestExecution> findAllByRequestIdAndOwner_IdOrderByExecutedAtDesc(Long requestId, Long ownerId,
                                                                            Pageable pageable);
    Optional<TestExecution> findByIdAndOwner_Id(Long id, Long ownerId);
    void deleteByIdAndOwner_Id(Long id, Long ownerId);
}
