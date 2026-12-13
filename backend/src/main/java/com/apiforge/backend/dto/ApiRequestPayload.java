package com.apiforge.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.Valid;
import java.util.List;

public record ApiRequestPayload(
        @NotBlank(message = "Name is required") String name,
        @NotBlank(message = "Method is required")
        @Pattern(regexp = "GET|POST|PUT|PATCH|DELETE", flags = Pattern.Flag.CASE_INSENSITIVE,
                message = "Method must be GET, POST, PUT, PATCH, or DELETE") String method,
        @NotBlank(message = "URL is required") String url,
        String headers,
        String body,
        List<@Valid ApiAssertionPayload> assertions) {
}
