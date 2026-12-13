package com.apiforge.backend;

import com.apiforge.backend.repository.ApiRequestRepository;
import com.apiforge.backend.repository.ApiUserRepository;
import com.apiforge.backend.repository.ApiCollectionRequestRepository;
import com.apiforge.backend.repository.ScheduledTestRepository;
import com.apiforge.backend.service.ApiRequestService;
import com.apiforge.backend.service.AssertionEvaluator;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.data.redis.core.StringRedisTemplate;
import tools.jackson.databind.json.JsonMapper;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ApiRequestOwnershipTests {

    @Test
    void requestOwnedByAnotherAccountIsReportedAsNotFound() {
        ApiRequestRepository requestRepository = mock(ApiRequestRepository.class);
        ApiUserRepository userRepository = mock(ApiUserRepository.class);
        ApiRequestService service = new ApiRequestService(requestRepository, userRepository,
                mock(ApiCollectionRequestRepository.class), mock(AssertionEvaluator.class),
                mock(ScheduledTestRepository.class), mock(StringRedisTemplate.class),
                JsonMapper.builder().build(), 300);
        when(requestRepository.findByIdAndOwner_Id(42L, 9L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> service.getRequest(42L, 9L));

        assertEquals(404, exception.getStatusCode().value());
    }
}
