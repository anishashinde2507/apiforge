package com.apiforge.backend.controller;

import com.apiforge.backend.dto.AsyncExecutionJobResponse;
import com.apiforge.backend.service.AsyncExecutionService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
@RequestMapping("/api/async-executions")
public class AsyncExecutionController {
    private final AsyncExecutionService service;
    public AsyncExecutionController(AsyncExecutionService service) { this.service = service; }
    @PostMapping("/requests/{requestId}")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public AsyncExecutionJobResponse submit(@PathVariable Long requestId, @AuthenticationPrincipal Jwt jwt) {
        return service.submit(requestId, Long.valueOf(jwt.getClaimAsString("uid")));
    }
    @GetMapping("/{jobId}")
    public AsyncExecutionJobResponse get(@PathVariable UUID jobId, @AuthenticationPrincipal Jwt jwt) {
        return service.get(jobId, Long.valueOf(jwt.getClaimAsString("uid")));
    }
}
