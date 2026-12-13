package com.apiforge.backend.dto;

import com.apiforge.backend.entity.TestExecution;
import java.time.Instant;
import java.util.UUID;

public record ExecutionHistoryResponse(Long id, UUID executionId, Long requestId, String requestName,
                                       String method, String url, String triggerType, String status,
                                       Integer statusCode, Long responseTimeMs, boolean bodyTruncated,
                                       boolean assertionsPassed, String error, String responseHeaders,
                                       String responseBody, String assertionResults, Instant executedAt) {
    public static ExecutionHistoryResponse from(TestExecution execution) {
        return new ExecutionHistoryResponse(execution.getId(), execution.getExecutionId(),
                execution.getRequestId(), execution.getRequestName(), execution.getMethod(), execution.getUrl(),
                execution.getTriggerType().name(), execution.getStatus().name(), execution.getStatusCode(),
                execution.getResponseTimeMs(), execution.isBodyTruncated(), execution.isAssertionsPassed(),
                execution.getError(), execution.getResponseHeaders(), execution.getResponseBody(),
                execution.getAssertionResults(), execution.getExecutedAt());
    }
}
