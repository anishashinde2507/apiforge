package com.apiforge.backend.service;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import java.util.UUID;

@Component
public class AsyncExecutionConsumer {
    private final AsyncExecutionService service;
    public AsyncExecutionConsumer(AsyncExecutionService service) { this.service = service; }
    @KafkaListener(topics = AsyncExecutionService.TOPIC, groupId = "apiforge-execution-workers")
    public void receive(String jobId) { service.process(UUID.fromString(jobId)); }
}
