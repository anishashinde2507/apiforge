package com.apiforge.backend.dto;

import com.apiforge.backend.entity.ApiRequest;

import java.time.Instant;

public record ApiRequestResponse(
        Long id,
        String name,
        String method,
        String url,
        String headers,
        String body,
        Instant createdAt,
        Instant updatedAt,
        java.util.List<ApiAssertionResponse> assertions) {

    public static ApiRequestResponse from(ApiRequest request) {
        return new ApiRequestResponse(request.getId(), request.getName(), request.getMethod(),
                request.getUrl(), request.getHeaders(), request.getBody(), request.getCreatedAt(),
                request.getUpdatedAt(), request.getAssertions().stream().map(ApiAssertionResponse::from).toList());
    }
}
