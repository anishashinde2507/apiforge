package com.apiforge.backend.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "async_execution_jobs", indexes = @Index(name = "idx_async_jobs_owner_created", columnList = "owner_id, created_at"))
public class AsyncExecutionJob {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, updatable = false)
    private UUID jobId;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private ApiUser owner;
    @Column(name = "request_id", nullable = false)
    private Long requestId;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private AsyncExecutionStatus status;
    @Column(columnDefinition = "TEXT")
    private String resultJson;
    @Column(length = 2000)
    private String error;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected AsyncExecutionJob() { }
    public AsyncExecutionJob(ApiUser owner, Long requestId) {
        this.jobId = UUID.randomUUID(); this.owner = owner; this.requestId = requestId;
        this.status = AsyncExecutionStatus.QUEUED; this.createdAt = Instant.now(); this.updatedAt = createdAt;
    }
    public void markRunning() { status = AsyncExecutionStatus.RUNNING; touch(); }
    public void complete(String resultJson) { status = AsyncExecutionStatus.COMPLETED; this.resultJson = resultJson; touch(); }
    public void fail(String error) { status = AsyncExecutionStatus.FAILED; this.error = error; touch(); }
    private void touch() { updatedAt = Instant.now(); }
    public Long getId() { return id; }
    public UUID getJobId() { return jobId; }
    public ApiUser getOwner() { return owner; }
    public Long getRequestId() { return requestId; }
    public AsyncExecutionStatus getStatus() { return status; }
    public String getResultJson() { return resultJson; }
    public String getError() { return error; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
