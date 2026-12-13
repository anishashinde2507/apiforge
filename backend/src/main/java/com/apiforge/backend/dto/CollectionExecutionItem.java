package com.apiforge.backend.dto;

public record CollectionExecutionItem(Long requestId, String requestName, int position,
                                      boolean passed, ApiExecutionResponse execution, String error) {
}
