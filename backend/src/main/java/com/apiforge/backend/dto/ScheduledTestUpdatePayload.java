package com.apiforge.backend.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record ScheduledTestUpdatePayload(@Min(5) @Max(10080) int intervalMinutes, boolean enabled) {
}
