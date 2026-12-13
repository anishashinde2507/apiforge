package com.apiforge.backend.controller;

import com.apiforge.backend.dto.ExecutionHistoryResponse;
import com.apiforge.backend.dto.ExecutionHistorySummaryResponse;
import com.apiforge.backend.service.TestExecutionService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/executions")
public class ExecutionHistoryController {
    private final TestExecutionService service;

    public ExecutionHistoryController(TestExecutionService service) { this.service = service; }

    @GetMapping
    public List<ExecutionHistorySummaryResponse> list(@RequestParam(defaultValue = "50") int limit,
                                                      @AuthenticationPrincipal Jwt jwt) {
        return service.list(userId(jwt), limit);
    }

    @GetMapping("/{id}")
    public ExecutionHistoryResponse get(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return service.get(id, userId(jwt));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        service.delete(id, userId(jwt));
    }

    private Long userId(Jwt jwt) { return Long.valueOf(jwt.getClaimAsString("uid")); }
}
