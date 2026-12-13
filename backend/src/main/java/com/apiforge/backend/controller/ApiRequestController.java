package com.apiforge.backend.controller;

import com.apiforge.backend.dto.ApiRequestPayload;
import com.apiforge.backend.dto.ApiRequestResponse;
import com.apiforge.backend.dto.ApiExecutionResponse;
import com.apiforge.backend.service.ApiRequestService;
import com.apiforge.backend.service.TestExecutionService;
import com.apiforge.backend.dto.ExecutionHistoryResponse;
import com.apiforge.backend.dto.ExecutionHistorySummaryResponse;
import com.apiforge.backend.entity.ExecutionTrigger;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/requests")
@Validated
public class ApiRequestController {

    private final ApiRequestService service;
    private final TestExecutionService executionService;

    public ApiRequestController(ApiRequestService service, TestExecutionService executionService) {
        this.service = service;
        this.executionService = executionService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiRequestResponse createRequest(@Valid @RequestBody ApiRequestPayload request,
                                            @AuthenticationPrincipal Jwt jwt) {
        return service.createRequest(request, userId(jwt));
    }

    @GetMapping
    public List<ApiRequestResponse> getAllRequests(@AuthenticationPrincipal Jwt jwt) {
        return service.getAllRequests(userId(jwt));
    }

    @GetMapping("/{id}")
    public ApiRequestResponse getRequest(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return service.getRequest(id, userId(jwt));
    }

    @PutMapping("/{id}")
    public ApiRequestResponse updateRequest(@PathVariable Long id,
                                            @Valid @RequestBody ApiRequestPayload request,
                                            @AuthenticationPrincipal Jwt jwt) {
        return service.updateRequest(id, request, userId(jwt));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteRequest(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        service.deleteRequest(id, userId(jwt));
    }

    @PostMapping("/{id}/execute")
    public ApiExecutionResponse executeRequest(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return executionService.executeSavedRequest(id, userId(jwt), ExecutionTrigger.MANUAL);
    }

    @PostMapping("/execute")
    public ApiExecutionResponse executeTransientRequest(@Valid @RequestBody ApiRequestPayload request,
                                                        @AuthenticationPrincipal Jwt jwt) {
        return executionService.executeTransientRequest(request, userId(jwt), ExecutionTrigger.MANUAL);
    }

    @GetMapping("/{id}/executions")
    public List<ExecutionHistorySummaryResponse> listExecutions(@PathVariable Long id,
                                                                @RequestParam(defaultValue = "50") int limit,
                                                                @AuthenticationPrincipal Jwt jwt) {
        return executionService.listForRequest(id, userId(jwt), limit);
    }

    private Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getClaimAsString("uid"));
    }
}
