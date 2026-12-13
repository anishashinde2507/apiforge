package com.apiforge.backend.service;

import com.apiforge.backend.dto.AsyncExecutionJobResponse;
import com.apiforge.backend.dto.ApiExecutionResponse;
import com.apiforge.backend.entity.AsyncExecutionJob;
import com.apiforge.backend.entity.ExecutionTrigger;
import com.apiforge.backend.entity.AsyncExecutionStatus;
import com.apiforge.backend.repository.ApiRequestRepository;
import com.apiforge.backend.repository.ApiUserRepository;
import com.apiforge.backend.repository.AsyncExecutionJobRepository;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;
import java.util.UUID;

@Service
public class AsyncExecutionService {
    public static final String TOPIC = "apiforge.execution.jobs";
    private final ApiRequestRepository requests;
    private final ApiUserRepository users;
    private final AsyncExecutionJobRepository jobs;
    private final KafkaTemplate<Object, Object> kafka;
    private final ApplicationEventPublisher events;
    private final ObjectMapper mapper;
    private final TestExecutionService executionService;
    private final AsyncExecutionJobStateService jobState;

    public AsyncExecutionService(ApiRequestRepository requests, ApiUserRepository users,
                                 AsyncExecutionJobRepository jobs, KafkaTemplate<Object, Object> kafka,
                                 ApplicationEventPublisher events,
                                 ObjectMapper mapper, TestExecutionService executionService,
                                 AsyncExecutionJobStateService jobState) {
        this.requests = requests; this.users = users; this.jobs = jobs; this.kafka = kafka;
        this.events = events;
        this.mapper = mapper; this.executionService = executionService;
        this.jobState = jobState;
    }

    @Transactional
    public AsyncExecutionJobResponse submit(Long requestId, Long ownerId) {
        if (!requests.existsByIdAndOwner_Id(requestId, ownerId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "API request " + requestId + " was not found");
        }
        var owner = users.findById(ownerId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authenticated user was not found"));
        AsyncExecutionJob job = jobs.save(new AsyncExecutionJob(owner, requestId));
        events.publishEvent(new JobQueued(job.getJobId()));
        return AsyncExecutionJobResponse.from(job);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publish(JobQueued event) {
        String key = event.jobId().toString();
        kafka.send(TOPIC, key, key).whenComplete((result, error) -> {
            if (error != null) fail(event.jobId(), "Execution could not be queued");
        });
    }

    @Transactional(readOnly = true)
    public AsyncExecutionJobResponse get(UUID jobId, Long ownerId) {
        return jobs.findByJobIdAndOwner_Id(jobId, ownerId).map(AsyncExecutionJobResponse::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Execution job was not found"));
    }

    public void process(UUID jobId) {
        var claimed = jobState.claim(jobId);
        if (claimed == null) return;
        try {
            ApiExecutionResponse result = executionService.executeSavedRequest(claimed.requestId(),
                    claimed.ownerId(), ExecutionTrigger.MANUAL);
            jobState.complete(jobId, mapper.writeValueAsString(result));
        } catch (Exception exception) {
            jobState.fail(jobId, "Request execution failed");
        }
    }

    @Transactional
    public void fail(UUID jobId, String message) {
        jobs.findByJobId(jobId).ifPresent(job -> job.fail(message));
    }

    public record JobQueued(UUID jobId) { }
}
