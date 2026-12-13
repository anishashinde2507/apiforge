package com.apiforge.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ApiAssertionPayload(
        @NotNull AssertionType type,
        @Size(max = 500) String path,
        @NotBlank @Size(max = 2000) String expectedValue) {
}
