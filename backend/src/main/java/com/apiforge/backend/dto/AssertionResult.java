package com.apiforge.backend.dto;

public record AssertionResult(Long assertionId, AssertionType type, boolean passed, String message) {
}
