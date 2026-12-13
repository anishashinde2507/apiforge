package com.apiforge.backend.service;

import com.apiforge.backend.dto.ScheduledTestPayload;
import com.apiforge.backend.dto.ScheduledTestResponse;
import com.apiforge.backend.dto.ScheduledTestUpdatePayload;
import com.apiforge.backend.entity.ScheduledTest;
import com.apiforge.backend.repository.ApiRequestRepository;
import com.apiforge.backend.repository.ApiUserRepository;
import com.apiforge.backend.repository.ScheduledTestRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.util.List;

@Service
public class ScheduledTestService {
    private final ScheduledTestRepository scheduleRepository;
    private final ApiRequestRepository requestRepository;
    private final ApiUserRepository userRepository;

    public ScheduledTestService(ScheduledTestRepository scheduleRepository,
                                ApiRequestRepository requestRepository,
                                ApiUserRepository userRepository) {
        this.scheduleRepository = scheduleRepository;
        this.requestRepository = requestRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public ScheduledTestResponse create(ScheduledTestPayload payload, Long ownerId) {
        var owner = userRepository.findById(ownerId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authenticated user was not found"));
        var request = requestRepository.findByIdAndOwner_Id(payload.requestId(), ownerId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "API request " + payload.requestId() + " was not found"));
        Instant now = Instant.now();
        ScheduledTest scheduledTest = scheduleRepository.save(new ScheduledTest(owner, request,
                payload.intervalMinutes(), payload.enabled(), now.plusSeconds(payload.intervalMinutes() * 60L)));
        return ScheduledTestResponse.from(scheduledTest);
    }

    @Transactional(readOnly = true)
    public List<ScheduledTestResponse> list(Long ownerId) {
        return scheduleRepository.findAllByOwner_IdOrderByCreatedAtDesc(ownerId).stream()
                .map(ScheduledTestResponse::from).toList();
    }

    @Transactional
    public ScheduledTestResponse update(Long id, ScheduledTestUpdatePayload payload, Long ownerId) {
        ScheduledTest scheduledTest = findOwned(id, ownerId);
        int previousInterval = scheduledTest.getIntervalMinutes();
        boolean wasEnabled = scheduledTest.isEnabled();
        Instant nextRunAt = scheduledTest.getNextRunAt();
        if (payload.intervalMinutes() != previousInterval || (!wasEnabled && payload.enabled())) {
            nextRunAt = Instant.now().plusSeconds(payload.intervalMinutes() * 60L);
        }
        scheduledTest.update(payload.intervalMinutes(), payload.enabled(), nextRunAt);
        return ScheduledTestResponse.from(scheduleRepository.save(scheduledTest));
    }

    @Transactional
    public void delete(Long id, Long ownerId) {
        scheduleRepository.delete(findOwned(id, ownerId));
    }

    @Transactional
    public List<DueScheduledTest> claimDue(Instant now) {
        List<Long> candidates = scheduleRepository
                .findAllByEnabledTrueAndNextRunAtLessThanEqualOrderByNextRunAtAsc(now, PageRequest.of(0, 50))
                .stream().map(ScheduledTest::getId).toList();
        java.util.ArrayList<DueScheduledTest> claimed = new java.util.ArrayList<>();
        for (Long id : candidates) {
            scheduleRepository.findByIdForUpdate(id).ifPresent(scheduledTest -> {
                if (scheduledTest.isEnabled() && !scheduledTest.getNextRunAt().isAfter(now)) {
                    scheduledTest.claimRun(now);
                    claimed.add(new DueScheduledTest(scheduledTest.getId(),
                            scheduledTest.getRequest().getId(), scheduledTest.getOwner().getId()));
                }
            });
        }
        return List.copyOf(claimed);
    }

    private ScheduledTest findOwned(Long id, Long ownerId) {
        return scheduleRepository.findByIdAndOwner_Id(id, ownerId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Scheduled test " + id + " was not found"));
    }

    public record DueScheduledTest(Long scheduleId, Long requestId, Long ownerId) { }
}
