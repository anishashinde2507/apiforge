package com.apiforge.backend.dto;

import com.apiforge.backend.entity.AsyncExecutionJob;
import com.apiforge.backend.entity.AsyncExecutionStatus;
import java.time.Instant;
import java.util.UUID;

public record AsyncExecutionJobResponse(UUID jobId, Long requestId, AsyncExecutionStatus status,
                                       String resultJson, String error, Instant createdAt, Instant updatedAt) {
    public static AsyncExecutionJobResponse from(AsyncExecutionJob job) {
        return new AsyncExecutionJobResponse(job.getJobId(), job.getRequestId(), job.getStatus(),
                job.getResultJson(), job.getError(), job.getCreatedAt(), job.getUpdatedAt());
    }
}
