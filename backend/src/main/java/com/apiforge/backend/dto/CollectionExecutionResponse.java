package com.apiforge.backend.dto;

import java.util.List;

public record CollectionExecutionResponse(Long collectionId, String collectionName,
                                          List<CollectionExecutionItem> results) {
}
