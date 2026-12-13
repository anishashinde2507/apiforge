package com.apiforge.backend.service;

import com.apiforge.backend.dto.ApiExecutionResponse;
import com.apiforge.backend.dto.ApiRequestPayload;
import com.apiforge.backend.dto.ExecutionHistoryResponse;
import com.apiforge.backend.dto.ExecutionHistorySummaryResponse;
import com.apiforge.backend.entity.ExecutionStatus;
import com.apiforge.backend.entity.ExecutionTrigger;
import com.apiforge.backend.entity.TestExecution;
import com.apiforge.backend.repository.ApiRequestRepository;
import com.apiforge.backend.repository.ApiUserRepository;
import com.apiforge.backend.repository.TestExecutionRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.function.Supplier;

@Service
public class TestExecutionService {
    private final ApiRequestRepository requestRepository;
    private final ApiUserRepository userRepository;
    private final TestExecutionRepository executionRepository;
    private final ApiRequestExecutionService executionService;
    private final ObjectMapper objectMapper;

    public TestExecutionService(ApiRequestRepository requestRepository, ApiUserRepository userRepository,
                                TestExecutionRepository executionRepository,
                                ApiRequestExecutionService executionService, ObjectMapper objectMapper) {
        this.requestRepository = requestRepository;
        this.userRepository = userRepository;
        this.executionRepository = executionRepository;
        this.executionService = executionService;
        this.objectMapper = objectMapper;
    }

    public ApiExecutionResponse executeSavedRequest(Long requestId, Long ownerId, ExecutionTrigger trigger) {
        var request = requestRepository.findByIdAndOwner_Id(requestId, ownerId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "API request " + requestId + " was not found"));
        var owner = userRepository.findById(ownerId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authenticated user was not found"));
        return record(owner, requestId, request.getName(), request.getMethod(), request.getUrl(), trigger,
                () -> executionService.executeSavedRequest(requestId, ownerId));
    }

    public ApiExecutionResponse executeTransientRequest(ApiRequestPayload payload, Long ownerId,
                                                        ExecutionTrigger trigger) {
        var owner = userRepository.findById(ownerId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authenticated user was not found"));
        return record(owner, null, payload.name(), payload.method(), payload.url(), trigger,
                () -> executionService.executeTransientRequest(payload));
    }

    @Transactional(readOnly = true)
    public List<ExecutionHistorySummaryResponse> list(Long ownerId, int limit) {
        validateLimit(limit);
        return executionRepository.findAllByOwner_IdOrderByExecutedAtDesc(ownerId, PageRequest.of(0, limit))
                .stream().map(ExecutionHistorySummaryResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<ExecutionHistorySummaryResponse> listForRequest(Long requestId, Long ownerId, int limit) {
        validateLimit(limit);
        if (!requestRepository.existsByIdAndOwner_Id(requestId, ownerId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "API request " + requestId + " was not found");
        }
        return executionRepository.findAllByRequestIdAndOwner_IdOrderByExecutedAtDesc(
                        requestId, ownerId, PageRequest.of(0, limit))
                .stream().map(ExecutionHistorySummaryResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public ExecutionHistoryResponse get(Long id, Long ownerId) {
        return executionRepository.findByIdAndOwner_Id(id, ownerId).map(ExecutionHistoryResponse::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Execution " + id + " was not found"));
    }

    @Transactional
    public void delete(Long id, Long ownerId) {
        if (executionRepository.findByIdAndOwner_Id(id, ownerId).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Execution " + id + " was not found");
        }
        executionRepository.deleteByIdAndOwner_Id(id, ownerId);
    }

    private ApiExecutionResponse record(com.apiforge.backend.entity.ApiUser owner, Long requestId,
                                        String name, String method, String url, ExecutionTrigger trigger,
                                        Supplier<ApiExecutionResponse> execution) {
        long start = System.nanoTime();
        try {
            ApiExecutionResponse response = execution.get();
            save(owner, requestId, name, method, url, trigger,
                    response.assertionsPassed() ? ExecutionStatus.PASSED : ExecutionStatus.FAILED,
                    response.statusCode(), response.responseTimeMs(), response.bodyTruncated(),
                    response.assertionsPassed(), null, json(response.headers(), "{}"), response.body(),
                    json(response.assertions(), "[]"));
            return response;
        } catch (RuntimeException exception) {
            long elapsedMs = (System.nanoTime() - start) / 1_000_000;
            save(owner, requestId, name, method, url, trigger, ExecutionStatus.FAILED,
                    null, elapsedMs, false, false, safeMessage(exception), null, null, null);
            throw exception;
        }
    }

    private void save(com.apiforge.backend.entity.ApiUser owner, Long requestId, String name, String method,
                      String url, ExecutionTrigger trigger, ExecutionStatus status, Integer statusCode,
                      Long responseTimeMs, boolean bodyTruncated, boolean assertionsPassed, String error,
                      String headers, String body, String assertions) {
        executionRepository.save(new TestExecution(owner, requestId, fit(name, 120), fit(method, 10),
                fit(url, 2048), trigger, status, statusCode, responseTimeMs, bodyTruncated,
                assertionsPassed, fit(error, 2000), headers, body, assertions));
    }

    private String json(Object value, String fallback) {
        try { return objectMapper.writeValueAsString(value); }
        catch (RuntimeException exception) { return fallback; }
    }

    private String safeMessage(RuntimeException exception) {
        if (exception instanceof ResponseStatusException status && status.getReason() != null) {
            return status.getReason();
        }
        return "Request execution failed";
    }

    private String fit(String value, int maxLength) {
        if (value == null) return null;
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }

    private void validateLimit(int limit) {
        if (limit < 1 || limit > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "History limit must be between 1 and 100");
        }
    }
}
