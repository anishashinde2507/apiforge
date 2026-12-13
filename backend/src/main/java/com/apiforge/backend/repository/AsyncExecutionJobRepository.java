package com.apiforge.backend.repository;

import com.apiforge.backend.entity.AsyncExecutionJob;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.UUID;

public interface AsyncExecutionJobRepository extends JpaRepository<AsyncExecutionJob, Long> {
    Optional<AsyncExecutionJob> findByJobIdAndOwner_Id(UUID jobId, Long ownerId);
    Optional<AsyncExecutionJob> findByJobId(UUID jobId);
}
