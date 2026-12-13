package com.apiforge.backend;

import com.apiforge.backend.dto.ApiExecutionResponse;
import com.apiforge.backend.entity.ApiRequest;
import com.apiforge.backend.entity.ExecutionStatus;
import com.apiforge.backend.entity.ExecutionTrigger;
import com.apiforge.backend.entity.TestExecution;
import com.apiforge.backend.repository.ApiRequestRepository;
import com.apiforge.backend.repository.ApiUserRepository;
import com.apiforge.backend.repository.TestExecutionRepository;
import com.apiforge.backend.service.ApiRequestExecutionService;
import com.apiforge.backend.service.TestExecutionService;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TestExecutionServiceTests {
    private final ApiRequestRepository requestRepository = mock(ApiRequestRepository.class);
    private final ApiUserRepository userRepository = mock(ApiUserRepository.class);
    private final TestExecutionRepository historyRepository = mock(TestExecutionRepository.class);
    private final ApiRequestExecutionService executionService = mock(ApiRequestExecutionService.class);
    private final TestExecutionService service = new TestExecutionService(requestRepository, userRepository,
            historyRepository, executionService, new ObjectMapper());

    @Test
    void successfulExecutionStoresResponseAndTrigger() {
        ApiRequest request = mock(ApiRequest.class);
        var owner = mock(com.apiforge.backend.entity.ApiUser.class);
        when(requestRepository.findByIdAndOwner_Id(12L, 3L)).thenReturn(Optional.of(request));
        when(userRepository.findById(3L)).thenReturn(Optional.of(owner));
        when(request.getName()).thenReturn("Get status");
        when(request.getMethod()).thenReturn("GET");
        when(request.getUrl()).thenReturn("https://example.com/status");
        when(executionService.executeSavedRequest(12L, 3L)).thenReturn(new ApiExecutionResponse(
                200, Map.of(), "{\"ok\":true}", 22, false, List.of(), true));

        service.executeSavedRequest(12L, 3L, ExecutionTrigger.SCHEDULED);

        var captor = org.mockito.ArgumentCaptor.forClass(TestExecution.class);
        verify(historyRepository).save(captor.capture());
        assertEquals(ExecutionStatus.PASSED, captor.getValue().getStatus());
        assertEquals(ExecutionTrigger.SCHEDULED, captor.getValue().getTriggerType());
        assertEquals(200, captor.getValue().getStatusCode());
        assertEquals("{\"ok\":true}", captor.getValue().getResponseBody());
    }

    @Test
    void failedRequestIsStoredThenItsHttpErrorIsReturned() {
        ApiRequest request = mock(ApiRequest.class);
        var owner = mock(com.apiforge.backend.entity.ApiUser.class);
        when(requestRepository.findByIdAndOwner_Id(12L, 3L)).thenReturn(Optional.of(request));
        when(userRepository.findById(3L)).thenReturn(Optional.of(owner));
        when(request.getName()).thenReturn("Unavailable");
        when(request.getMethod()).thenReturn("GET");
        when(request.getUrl()).thenReturn("https://example.com/status");
        when(executionService.executeSavedRequest(12L, 3L)).thenThrow(
                new ResponseStatusException(org.springframework.http.HttpStatus.BAD_GATEWAY, "Could not connect"));

        assertThrows(ResponseStatusException.class,
                () -> service.executeSavedRequest(12L, 3L, ExecutionTrigger.MANUAL));

        var captor = org.mockito.ArgumentCaptor.forClass(TestExecution.class);
        verify(historyRepository).save(captor.capture());
        assertEquals(ExecutionStatus.FAILED, captor.getValue().getStatus());
        assertEquals("Could not connect", captor.getValue().getError());
    }
}
