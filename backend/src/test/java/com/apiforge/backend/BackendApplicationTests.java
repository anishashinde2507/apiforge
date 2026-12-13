package com.apiforge.backend;

import com.apiforge.backend.dto.ApiExecutionResponse;
import com.apiforge.backend.dto.ApiRequestResponse;
import com.apiforge.backend.exception.GlobalExceptionHandler;
import com.apiforge.backend.service.ApiRequestService;
import com.apiforge.backend.service.TestExecutionService;
import com.apiforge.backend.entity.ExecutionTrigger;
import com.apiforge.backend.controller.ApiRequestController;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.http.MediaType;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(value = ApiRequestController.class, properties =
        "apiforge.jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=")
@Import({GlobalExceptionHandler.class, BackendApplicationTests.PrincipalResolverConfiguration.class})
@AutoConfigureMockMvc(addFilters = false)
class BackendApplicationTests {

    @TestConfiguration
    static class PrincipalResolverConfiguration implements WebMvcConfigurer {
        @Override
        public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
            resolvers.add(new AuthenticationPrincipalArgumentResolver());
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ApiRequestService requestService;

    @MockitoBean
    private TestExecutionService executionService;

    @BeforeEach
    void authenticateControllerRequest() {
        Jwt jwt = Jwt.withTokenValue("test-token").header("alg", "HS256")
                .subject("test@example.com").claim("uid", "1").build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void createRequestValidatesInputAndReturnsCreatedResponse() throws Exception {
        when(requestService.createRequest(any(), org.mockito.ArgumentMatchers.anyLong())).thenReturn(sampleRequest());

        mockMvc.perform(post("/api/requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Health check","method":"get","url":"https://example.com/health",
                                 "headers":"{}","body":""}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.method").value("GET"));
    }

    @Test
    void invalidRequestReturnsFieldValidationDetails() throws Exception {
        mockMvc.perform(post("/api/requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"method\":\"TRACE\",\"url\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.name").exists())
                .andExpect(jsonPath("$.details.method").exists());
    }

    @Test
    void executeRouteReturnsExternalResponse() throws Exception {
        when(executionService.executeSavedRequest(7L, 1L, ExecutionTrigger.MANUAL)).thenReturn(new ApiExecutionResponse(
                200, Map.of("content-type", List.of("application/json")), "{\"ok\":true}", 35, false,
                List.of(), true));

        mockMvc.perform(post("/api/requests/7/execute"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusCode").value(200))
                .andExpect(jsonPath("$.responseTimeMs").value(35))
                .andExpect(jsonPath("$.body").value("{\"ok\":true}"));
    }

    @Test
    void executeTransientRouteAcceptsAnUnsavedRequest() throws Exception {
        when(executionService.executeTransientRequest(any(), org.mockito.ArgumentMatchers.anyLong(),
                org.mockito.ArgumentMatchers.eq(ExecutionTrigger.MANUAL))).thenReturn(new ApiExecutionResponse(
                204, Map.of(), "", 12, false, List.of(), true));

        mockMvc.perform(post("/api/requests/execute")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"One-off check","method":"GET","url":"https://example.com/health",
                                 "headers":"{}","body":""}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusCode").value(204));
    }

    private ApiRequestResponse sampleRequest() {
        Instant now = Instant.parse("2026-01-01T00:00:00Z");
        return new ApiRequestResponse(7L, "Health check", "GET", "https://example.com/health",
                "{}", "", now, now, List.of());
    }
}
