package com.apiforge.backend.dto;

import java.util.List;
import java.util.Map;

public record ApiExecutionResponse(int statusCode, Map<String, List<String>> headers, String body,
                                   long responseTimeMs, boolean bodyTruncated,
                                   List<AssertionResult> assertions, boolean assertionsPassed) {
}
