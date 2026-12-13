package com.apiforge.backend.controller;

import com.apiforge.backend.dto.ScheduledTestPayload;
import com.apiforge.backend.dto.ScheduledTestResponse;
import com.apiforge.backend.dto.ScheduledTestUpdatePayload;
import com.apiforge.backend.service.ScheduledTestService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/schedules")
public class ScheduledTestController {
    private final ScheduledTestService service;

    public ScheduledTestController(ScheduledTestService service) { this.service = service; }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ScheduledTestResponse create(@Valid @RequestBody ScheduledTestPayload payload,
                                        @AuthenticationPrincipal Jwt jwt) {
        return service.create(payload, userId(jwt));
    }

    @GetMapping
    public List<ScheduledTestResponse> list(@AuthenticationPrincipal Jwt jwt) {
        return service.list(userId(jwt));
    }

    @PutMapping("/{id}")
    public ScheduledTestResponse update(@PathVariable Long id,
                                        @Valid @RequestBody ScheduledTestUpdatePayload payload,
                                        @AuthenticationPrincipal Jwt jwt) {
        return service.update(id, payload, userId(jwt));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        service.delete(id, userId(jwt));
    }

    private Long userId(Jwt jwt) { return Long.valueOf(jwt.getClaimAsString("uid")); }
}
