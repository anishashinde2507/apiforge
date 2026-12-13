package com.apiforge.backend.service;

import com.apiforge.backend.entity.ExecutionTrigger;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;

@Component
public class ScheduledTestRunner {
    private static final Logger logger = LoggerFactory.getLogger(ScheduledTestRunner.class);
    private final ScheduledTestService scheduleService;
    private final TestExecutionService executionService;

    public ScheduledTestRunner(ScheduledTestService scheduleService, TestExecutionService executionService) {
        this.scheduleService = scheduleService;
        this.executionService = executionService;
    }

    @Scheduled(fixedDelayString = "${apiforge.scheduler.poll-interval-ms:30000}")
    public void runDueTests() {
        for (ScheduledTestService.DueScheduledTest scheduledTest : scheduleService.claimDue(Instant.now())) {
            try {
                executionService.executeSavedRequest(scheduledTest.requestId(), scheduledTest.ownerId(),
                        ExecutionTrigger.SCHEDULED);
            } catch (ResponseStatusException exception) {
                logger.warn("Scheduled API request {} failed: {}", scheduledTest.requestId(), exception.getReason());
            } catch (RuntimeException exception) {
                logger.error("Scheduled API request {} failed unexpectedly", scheduledTest.requestId(), exception);
            }
        }
    }
}
