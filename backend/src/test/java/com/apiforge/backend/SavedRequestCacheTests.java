package com.apiforge.backend;

import com.apiforge.backend.repository.ApiCollectionRequestRepository;
import com.apiforge.backend.repository.ApiRequestRepository;
import com.apiforge.backend.repository.ApiUserRepository;
import com.apiforge.backend.repository.ScheduledTestRepository;
import com.apiforge.backend.service.ApiRequestService;
import com.apiforge.backend.service.AssertionEvaluator;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

class SavedRequestCacheTests {
    @SuppressWarnings("unchecked")
    @Test
    void listReadUsesCachedAccountScopedValue() {
        ApiRequestRepository requests = mock(ApiRequestRepository.class);
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        ValueOperations<String, String> values = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(values);
        when(values.get("apiforge:saved-requests:list:12")).thenReturn("[]");
        ApiRequestService service = new ApiRequestService(requests, mock(ApiUserRepository.class),
                mock(ApiCollectionRequestRepository.class), mock(AssertionEvaluator.class),
                mock(ScheduledTestRepository.class), redis, JsonMapper.builder().build(), 300);

        assertTrue(service.getAllRequests(12L).isEmpty());
        verify(requests, never()).findAllByOwner_IdOrderByUpdatedAtDesc(anyLong());
    }
}
