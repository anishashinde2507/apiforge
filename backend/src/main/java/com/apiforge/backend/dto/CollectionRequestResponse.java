package com.apiforge.backend.dto;

import com.apiforge.backend.entity.ApiCollectionRequest;

public record CollectionRequestResponse(Long id, String name, String method, String url, int position) {
    public static CollectionRequestResponse from(ApiCollectionRequest item) {
        var request = item.getRequest();
        return new CollectionRequestResponse(request.getId(), request.getName(), request.getMethod(),
                request.getUrl(), item.getPosition());
    }
}
