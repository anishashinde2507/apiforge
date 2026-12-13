package com.apiforge.backend.repository;

import com.apiforge.backend.entity.ScheduledTest;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface ScheduledTestRepository extends JpaRepository<ScheduledTest, Long> {
    @EntityGraph(attributePaths = "request")
    List<ScheduledTest> findAllByOwner_IdOrderByCreatedAtDesc(Long ownerId);
    @EntityGraph(attributePaths = "request")
    Optional<ScheduledTest> findByIdAndOwner_Id(Long id, Long ownerId);
    List<ScheduledTest> findAllByEnabledTrueAndNextRunAtLessThanEqualOrderByNextRunAtAsc(Instant now,
                                                                                         Pageable pageable);
    void deleteAllByRequest_Id(Long requestId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from ScheduledTest s where s.id = :id")
    Optional<ScheduledTest> findByIdForUpdate(@Param("id") Long id);
}
