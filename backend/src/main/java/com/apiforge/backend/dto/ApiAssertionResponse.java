package com.apiforge.backend.dto;

import com.apiforge.backend.entity.ApiAssertion;

public record ApiAssertionResponse(Long id, AssertionType type, String path, String expectedValue) {
    public static ApiAssertionResponse from(ApiAssertion assertion) {
        return new ApiAssertionResponse(assertion.getId(), assertion.getType(),
                assertion.getPath(), assertion.getExpectedValue());
    }
}
