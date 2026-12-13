package com.apiforge.backend;

import com.apiforge.backend.entity.ApiRequest;
import com.apiforge.backend.entity.ApiUser;
import com.apiforge.backend.entity.ScheduledTest;
import com.apiforge.backend.repository.ApiRequestRepository;
import com.apiforge.backend.repository.ApiUserRepository;
import com.apiforge.backend.repository.ScheduledTestRepository;
import com.apiforge.backend.service.ScheduledTestService;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ScheduledTestServiceTests {
    @Test
    void dueScheduleIsLockedAndAdvancedBeforeExecution() {
        ScheduledTestRepository schedules = mock(ScheduledTestRepository.class);
        ScheduledTestService service = new ScheduledTestService(schedules,
                mock(ApiRequestRepository.class), mock(ApiUserRepository.class));
        Instant now = Instant.parse("2026-12-12T10:00:00Z");
        ScheduledTest scheduledTest = mock(ScheduledTest.class);
        ApiRequest request = mock(ApiRequest.class);
        ApiUser owner = mock(ApiUser.class);
        when(scheduledTest.getId()).thenReturn(8L);
        when(scheduledTest.isEnabled()).thenReturn(true);
        when(scheduledTest.getNextRunAt()).thenReturn(now.minusSeconds(1));
        when(scheduledTest.getRequest()).thenReturn(request);
        when(scheduledTest.getOwner()).thenReturn(owner);
        when(request.getId()).thenReturn(44L);
        when(owner.getId()).thenReturn(2L);
        when(schedules.findAllByEnabledTrueAndNextRunAtLessThanEqualOrderByNextRunAtAsc(
                eq(now), any(Pageable.class))).thenReturn(List.of(scheduledTest));
        when(schedules.findByIdForUpdate(8L)).thenReturn(Optional.of(scheduledTest));

        List<ScheduledTestService.DueScheduledTest> claimed = service.claimDue(now);

        assertEquals(List.of(new ScheduledTestService.DueScheduledTest(8L, 44L, 2L)), claimed);
        verify(scheduledTest).claimRun(now);
    }
}
