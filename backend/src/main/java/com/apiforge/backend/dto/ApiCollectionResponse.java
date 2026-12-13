package com.apiforge.backend.dto;

import com.apiforge.backend.entity.ApiCollection;
import java.time.Instant;
import java.util.List;

public record ApiCollectionResponse(Long id, String name, String description, Instant createdAt,
                                    Instant updatedAt, List<CollectionRequestResponse> requests) {
    public static ApiCollectionResponse from(ApiCollection collection, List<CollectionRequestResponse> requests) {
        return new ApiCollectionResponse(collection.getId(), collection.getName(), collection.getDescription(),
                collection.getCreatedAt(), collection.getUpdatedAt(), List.copyOf(requests));
    }
}
