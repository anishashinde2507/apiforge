package com.apiforge.backend.service;

import com.apiforge.backend.entity.AsyncExecutionJob;
import com.apiforge.backend.entity.AsyncExecutionStatus;
import com.apiforge.backend.repository.AsyncExecutionJobRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;

@Service
public class AsyncExecutionJobStateService {
    private final AsyncExecutionJobRepository jobs;
    public AsyncExecutionJobStateService(AsyncExecutionJobRepository jobs) { this.jobs = jobs; }

    @Transactional
    public ClaimedJob claim(UUID jobId) {
        AsyncExecutionJob job = jobs.findByJobId(jobId).orElse(null);
        if (job == null || (job.getStatus() != AsyncExecutionStatus.QUEUED
                && job.getStatus() != AsyncExecutionStatus.RUNNING)) return null;
        job.markRunning();
        return new ClaimedJob(job.getRequestId(), job.getOwner().getId());
    }

    @Transactional
    public void complete(UUID jobId, String result) {
        jobs.findByJobId(jobId).ifPresent(job -> job.complete(result));
    }

    @Transactional
    public void fail(UUID jobId, String message) {
        jobs.findByJobId(jobId).ifPresent(job -> job.fail(message));
    }

    public record ClaimedJob(Long requestId, Long ownerId) { }
}
