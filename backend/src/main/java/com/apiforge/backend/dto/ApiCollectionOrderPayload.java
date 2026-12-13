package com.apiforge.backend.dto;

import jakarta.validation.constraints.NotNull;
import java.util.List;

public record ApiCollectionOrderPayload(@NotNull List<@NotNull Long> requestIds) {
}
