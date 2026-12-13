package com.apiforge.backend.controller;

import com.apiforge.backend.dto.ApiCollectionPayload;
import com.apiforge.backend.dto.ApiCollectionResponse;
import com.apiforge.backend.dto.ApiCollectionOrderPayload;
import com.apiforge.backend.dto.CollectionExecutionResponse;
import com.apiforge.backend.service.ApiCollectionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/collections")
public class ApiCollectionController {
    private final ApiCollectionService service;

    public ApiCollectionController(ApiCollectionService service) { this.service = service; }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiCollectionResponse create(@Valid @RequestBody ApiCollectionPayload payload,
                                        @AuthenticationPrincipal Jwt jwt) {
        return service.create(payload, userId(jwt));
    }

    @GetMapping
    public List<ApiCollectionResponse> getAll(@AuthenticationPrincipal Jwt jwt) {
        return service.getAll(userId(jwt));
    }

    @GetMapping("/{id}")
    public ApiCollectionResponse get(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return service.get(id, userId(jwt));
    }

    @PutMapping("/{id}")
    public ApiCollectionResponse update(@PathVariable Long id, @Valid @RequestBody ApiCollectionPayload payload,
                                        @AuthenticationPrincipal Jwt jwt) {
        return service.update(id, payload, userId(jwt));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        service.delete(id, userId(jwt));
    }

    @PostMapping("/{id}/requests/{requestId}")
    public ApiCollectionResponse addRequest(@PathVariable Long id, @PathVariable Long requestId,
                                            @AuthenticationPrincipal Jwt jwt) {
        return service.addRequest(id, requestId, userId(jwt));
    }

    @DeleteMapping("/{id}/requests/{requestId}")
    public ApiCollectionResponse removeRequest(@PathVariable Long id, @PathVariable Long requestId,
                                               @AuthenticationPrincipal Jwt jwt) {
        return service.removeRequest(id, requestId, userId(jwt));
    }

    @PutMapping("/{id}/requests/order")
    public ApiCollectionResponse reorderRequests(@PathVariable Long id,
                                                 @Valid @RequestBody ApiCollectionOrderPayload payload,
                                                 @AuthenticationPrincipal Jwt jwt) {
        return service.reorderRequests(id, payload.requestIds(), userId(jwt));
    }

    @PostMapping("/{id}/execute")
    public CollectionExecutionResponse execute(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return service.execute(id, userId(jwt));
    }

    private Long userId(Jwt jwt) { return Long.valueOf(jwt.getClaimAsString("uid")); }
}
