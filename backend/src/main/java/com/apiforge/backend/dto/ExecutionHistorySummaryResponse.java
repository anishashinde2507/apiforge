package com.apiforge.backend.dto;

import com.apiforge.backend.entity.TestExecution;
import java.time.Instant;
import java.util.UUID;

public record ExecutionHistorySummaryResponse(Long id, UUID executionId, Long requestId, String requestName,
                                               String method, String url, String triggerType, String status,
                                               Integer statusCode, Long responseTimeMs, boolean bodyTruncated,
                                               boolean assertionsPassed, String error, String assertionResults,
                                               Instant executedAt) {
    public static ExecutionHistorySummaryResponse from(TestExecution execution) {
        return new ExecutionHistorySummaryResponse(execution.getId(), execution.getExecutionId(),
                execution.getRequestId(), execution.getRequestName(), execution.getMethod(), execution.getUrl(),
                execution.getTriggerType().name(), execution.getStatus().name(), execution.getStatusCode(),
                execution.getResponseTimeMs(), execution.isBodyTruncated(), execution.isAssertionsPassed(),
                execution.getError(), execution.getAssertionResults(), execution.getExecutedAt());
    }
}
