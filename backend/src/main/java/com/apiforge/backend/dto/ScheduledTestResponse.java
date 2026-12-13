package com.apiforge.backend.dto;

import com.apiforge.backend.entity.ScheduledTest;
import java.time.Instant;

public record ScheduledTestResponse(Long id, Long requestId, String requestName, String method, String url,
                                    int intervalMinutes, boolean enabled, Instant nextRunAt,
                                    Instant lastRunAt, Instant createdAt) {
    public static ScheduledTestResponse from(ScheduledTest scheduledTest) {
        var request = scheduledTest.getRequest();
        return new ScheduledTestResponse(scheduledTest.getId(), request.getId(), request.getName(),
                request.getMethod(), request.getUrl(), scheduledTest.getIntervalMinutes(),
                scheduledTest.isEnabled(), scheduledTest.getNextRunAt(), scheduledTest.getLastRunAt(),
                scheduledTest.getCreatedAt());
    }
}
