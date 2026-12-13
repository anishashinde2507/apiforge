package com.apiforge.backend;

import com.apiforge.backend.entity.ApiUser;
import com.apiforge.backend.entity.AsyncExecutionJob;
import com.apiforge.backend.repository.ApiRequestRepository;
import com.apiforge.backend.repository.ApiUserRepository;
import com.apiforge.backend.repository.AsyncExecutionJobRepository;
import com.apiforge.backend.service.AsyncExecutionService;
import com.apiforge.backend.service.AsyncExecutionJobStateService;
import com.apiforge.backend.service.TestExecutionService;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.util.ReflectionTestUtils;
import tools.jackson.databind.json.JsonMapper;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AsyncExecutionServiceTests {
    @Test
    void submitPersistsJobAndPublishesAfterCommitEvent() {
        ApiRequestRepository requests = mock(ApiRequestRepository.class);
        ApiUserRepository users = mock(ApiUserRepository.class);
        AsyncExecutionJobRepository jobs = mock(AsyncExecutionJobRepository.class);
        KafkaTemplate<Object, Object> kafka = mock(KafkaTemplate.class);
        ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
        ApiUser owner = new ApiUser("user@example.com", "hash");
        ReflectionTestUtils.setField(owner, "id", 7L);
        when(requests.existsByIdAndOwner_Id(21L, 7L)).thenReturn(true);
        when(users.findById(7L)).thenReturn(Optional.of(owner));
        when(jobs.save(any(AsyncExecutionJob.class))).thenAnswer(invocation -> invocation.getArgument(0));
        AsyncExecutionService service = new AsyncExecutionService(requests, users, jobs, kafka, events,
                JsonMapper.builder().build(), mock(TestExecutionService.class), mock(AsyncExecutionJobStateService.class));

        var response = service.submit(21L, 7L);

        assertEquals(21L, response.requestId());
        assertEquals("QUEUED", response.status().name());
        verify(events).publishEvent(any(AsyncExecutionService.JobQueued.class));
        verify(kafka, never()).send(anyString(), anyString(), anyString());
    }

    @Test
    void submitHidesRequestsOwnedByOtherAccounts() {
        ApiRequestRepository requests = mock(ApiRequestRepository.class);
        AsyncExecutionService service = new AsyncExecutionService(requests, mock(ApiUserRepository.class),
                mock(AsyncExecutionJobRepository.class), mock(KafkaTemplate.class),
                mock(ApplicationEventPublisher.class), JsonMapper.builder().build(), mock(TestExecutionService.class),
                mock(AsyncExecutionJobStateService.class));
        when(requests.existsByIdAndOwner_Id(21L, 7L)).thenReturn(false);

        assertThrows(org.springframework.web.server.ResponseStatusException.class,
                () -> service.submit(21L, 7L));
    }
}
