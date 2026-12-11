package com.apiforge.backend.service;

import com.apiforge.backend.dto.ApiRequestPayload;
import com.apiforge.backend.dto.ApiRequestResponse;
import com.apiforge.backend.entity.ApiRequest;
import com.apiforge.backend.repository.ApiRequestRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@Service
public class ApiRequestService {
    private final ApiRequestRepository repository;
    public ApiRequestService(ApiRequestRepository repository) { this.repository = repository; }
    public ApiRequestResponse createRequest(ApiRequestPayload payload) { return ApiRequestResponse.from(repository.save(toEntity(payload, new ApiRequest()))); }
    public List<ApiRequestResponse> getAllRequests() { return repository.findAll().stream().map(ApiRequestResponse::from).toList(); }
    public ApiRequestResponse getRequest(Long id) { return ApiRequestResponse.from(findRequest(id)); }
    public ApiRequestResponse updateRequest(Long id, ApiRequestPayload payload) { ApiRequest request=findRequest(id); return ApiRequestResponse.from(repository.save(toEntity(payload, request))); }
    public void deleteRequest(Long id) { repository.delete(findRequest(id)); }
    private ApiRequest findRequest(Long id) { return repository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "API request " + id + " was not found")); }
    private ApiRequest toEntity(ApiRequestPayload payload, ApiRequest request) { request.setName(payload.name().trim()); request.setMethod(payload.method().toUpperCase()); request.setUrl(payload.url().trim()); request.setHeaders(payload.headers()); request.setBody(payload.body()); return request; }
}
