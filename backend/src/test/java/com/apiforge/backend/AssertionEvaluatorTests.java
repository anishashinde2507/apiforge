package com.apiforge.backend;

import com.apiforge.backend.dto.ApiExecutionResponse;
import com.apiforge.backend.dto.ApiAssertionPayload;
import com.apiforge.backend.dto.AssertionResult;
import com.apiforge.backend.dto.AssertionType;
import com.apiforge.backend.service.AssertionEvaluator;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

class AssertionEvaluatorTests {
    private final AssertionEvaluator evaluator = new AssertionEvaluator(new ObjectMapper());
    private final ApiExecutionResponse response = new ApiExecutionResponse(201, Map.of(),
            "{\"data\":{\"items\":[{\"id\":42}]}}", 25, false, List.of(), true);

    @Test
    void evaluatesStatusTimeBodyAndJsonPathAssertions() {
        List<AssertionResult> results = evaluator.evaluatePayloads(List.of(
                new ApiAssertionPayload(AssertionType.STATUS_CODE_EQUALS, null, "201"),
                new ApiAssertionPayload(AssertionType.RESPONSE_TIME_LESS_THAN_MS, null, "100"),
                new ApiAssertionPayload(AssertionType.BODY_CONTAINS, null, "items"),
                new ApiAssertionPayload(AssertionType.JSON_PATH_EQUALS, "$.data.items[0].id", "42")), response);

        assertEquals(4, results.size());
        assertTrue(results.stream().allMatch(AssertionResult::passed));
    }

    @Test
    void invalidJsonPathIsReportedAsAFailedAssertion() {
        List<AssertionResult> results = evaluator.evaluatePayloads(List.of(
                new ApiAssertionPayload(AssertionType.JSON_PATH_EQUALS, "$.data.unknown", "x")), response);

        assertEquals(1, results.size());
        assertFalse(results.get(0).passed());
    }
}
