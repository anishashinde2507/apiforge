package com.apiforge.backend;

import com.apiforge.backend.service.DestinationPolicy;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertThrows;

class DestinationPolicyTests {

    private final DestinationPolicy policy = new DestinationPolicy();

    @Test
    void rejectsLoopbackUrl() {
        assertThrows(ResponseStatusException.class,
                () -> policy.validateUrl("http://127.0.0.1:8080/actuator"));
    }

    @Test
    void rejectsLocalhostAlias() {
        assertThrows(ResponseStatusException.class,
                () -> policy.validateUrl("http://localhost:5432/"));
    }

    @Test
    void rejectsNonHttpSchemes() {
        assertThrows(ResponseStatusException.class,
                () -> policy.validateUrl("file:///etc/passwd"));
    }
}
