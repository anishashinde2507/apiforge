package com.apiforge.backend.controller;
import com.apiforge.backend.dto.ApiExecutionResponse;
import com.apiforge.backend.dto.ApiRequestPayload;
import com.apiforge.backend.dto.ApiRequestResponse;
import com.apiforge.backend.service.ApiRequestExecutionService;
import com.apiforge.backend.service.ApiRequestService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController @RequestMapping("/api/requests") @Validated
public class ApiRequestController {
    private final ApiRequestService service; private final ApiRequestExecutionService executionService;
    public ApiRequestController(ApiRequestService service, ApiRequestExecutionService executionService) { this.service=service; this.executionService=executionService; }
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public ApiRequestResponse createRequest(@Valid @RequestBody ApiRequestPayload request) { return service.createRequest(request); }
    @GetMapping public List<ApiRequestResponse> getAllRequests() { return service.getAllRequests(); }
    @GetMapping("/{id}") public ApiRequestResponse getRequest(@PathVariable Long id) { return service.getRequest(id); }
    @PutMapping("/{id}") public ApiRequestResponse updateRequest(@PathVariable Long id, @Valid @RequestBody ApiRequestPayload request) { return service.updateRequest(id, request); }
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void deleteRequest(@PathVariable Long id) { service.deleteRequest(id); }
    @PostMapping("/{id}/execute") public ApiExecutionResponse executeRequest(@PathVariable Long id) { return executionService.executeSavedRequest(id); }
    @PostMapping("/execute") public ApiExecutionResponse executeTransientRequest(@Valid @RequestBody ApiRequestPayload request) { return executionService.executeTransientRequest(request); }
}
