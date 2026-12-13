package com.apiforge.backend.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record ScheduledTestPayload(@NotNull Long requestId,
                                   @Min(5) @Max(10080) int intervalMinutes,
                                   boolean enabled) {
}
