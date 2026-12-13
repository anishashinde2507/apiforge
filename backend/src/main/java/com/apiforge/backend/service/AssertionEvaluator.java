package com.apiforge.backend.service;

import com.apiforge.backend.dto.ApiAssertionPayload;
import com.apiforge.backend.dto.ApiExecutionResponse;
import com.apiforge.backend.dto.AssertionResult;
import com.apiforge.backend.dto.AssertionType;
import com.apiforge.backend.entity.ApiAssertion;
import org.springframework.stereotype.Component;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class AssertionEvaluator {
    private static final Pattern PATH_PART = Pattern.compile("\\.([A-Za-z_][A-Za-z0-9_-]*)|\\[(\\d+)]");
    private final ObjectMapper objectMapper;

    public AssertionEvaluator(ObjectMapper objectMapper) { this.objectMapper = objectMapper; }

    public List<AssertionResult> evaluate(List<ApiAssertion> assertions, ApiExecutionResponse response) {
        List<AssertionResult> results = new ArrayList<>(assertions.size());
        for (ApiAssertion assertion : assertions) {
            results.add(evaluate(assertion.getId(), assertion.getType(), assertion.getPath(),
                    assertion.getExpectedValue(), response));
        }
        return List.copyOf(results);
    }

    public List<AssertionResult> evaluatePayloads(List<ApiAssertionPayload> assertions, ApiExecutionResponse response) {
        if (assertions == null || assertions.isEmpty()) return List.of();
        validatePayloads(assertions);
        List<AssertionResult> results = new ArrayList<>(assertions.size());
        for (ApiAssertionPayload assertion : assertions) {
            results.add(evaluate(null, assertion.type(), assertion.path(), assertion.expectedValue(), response));
        }
        return List.copyOf(results);
    }

    public void validatePayloads(List<ApiAssertionPayload> assertions) {
        if (assertions == null) return;
        for (ApiAssertionPayload assertion : assertions) {
            try {
                switch (assertion.type()) {
                    case STATUS_CODE_EQUALS -> {
                        int status = Integer.parseInt(assertion.expectedValue().trim());
                        if (status < 100 || status > 599) throw new NumberFormatException();
                    }
                    case RESPONSE_TIME_LESS_THAN_MS -> {
                        if (Long.parseLong(assertion.expectedValue().trim()) < 1) throw new NumberFormatException();
                    }
                    case BODY_CONTAINS -> { }
                    case JSON_PATH_EQUALS -> validateJsonPath(assertion.path());
                }
            } catch (RuntimeException exception) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Invalid " + assertion.type() + " assertion configuration");
            }
        }
    }

    private void validateJsonPath(String expression) {
        if (expression == null || !expression.startsWith("$")) throw new IllegalArgumentException();
        Matcher matcher = PATH_PART.matcher(expression.substring(1));
        int end = 0;
        while (matcher.find()) {
            if (matcher.start() != end) throw new IllegalArgumentException();
            end = matcher.end();
        }
        if (end != expression.length() - 1) throw new IllegalArgumentException();
    }

    private AssertionResult evaluate(Long id, AssertionType type, String path, String expected, ApiExecutionResponse response) {
        try {
            boolean passed = switch (type) {
                case STATUS_CODE_EQUALS -> response.statusCode() == Integer.parseInt(expected.trim());
                case RESPONSE_TIME_LESS_THAN_MS -> response.responseTimeMs() < Long.parseLong(expected.trim());
                case BODY_CONTAINS -> response.body().contains(expected);
                case JSON_PATH_EQUALS -> jsonPathEquals(response.body(), path, expected);
            };
            return new AssertionResult(id, type, passed, passed ? "Assertion passed" : "Expected " + expected);
        } catch (Exception exception) {
            return new AssertionResult(id, type, false, exception.getMessage() == null
                    ? "Assertion could not be evaluated" : exception.getMessage());
        }
    }

    private boolean jsonPathEquals(String body, String expression, String expected) throws Exception {
        if (expression == null || !expression.startsWith("$") || body == null || body.isBlank()) {
            throw new IllegalArgumentException("JSONPath requires a JSON response body and a path beginning with $");
        }
        JsonNode node = objectMapper.readTree(body);
        Matcher matcher = PATH_PART.matcher(expression.substring(1));
        int end = 0;
        while (matcher.find()) {
            if (matcher.start() != end) throw new IllegalArgumentException("Unsupported JSONPath expression");
            String property = matcher.group(1);
            if (property != null) node = node == null ? null : node.get(property);
            else {
                int index = Integer.parseInt(matcher.group(2));
                node = node == null || !node.isArray() || index >= node.size() ? null : node.get(index);
            }
            end = matcher.end();
        }
        if (end != expression.length() - 1) throw new IllegalArgumentException("Unsupported JSONPath expression");
        if (node == null || node.isMissingNode() || node.isNull()) return false;
        String actual = node.isTextual() ? node.asString() : node.toString();
        return actual.equals(expected.trim());
    }
}
