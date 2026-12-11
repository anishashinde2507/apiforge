package com.apiforge.backend;
import com.apiforge.backend.controller.ApiRequestController;
import com.apiforge.backend.dto.ApiExecutionResponse;
import com.apiforge.backend.dto.ApiRequestResponse;
import com.apiforge.backend.exception.GlobalExceptionHandler;
import com.apiforge.backend.service.ApiRequestExecutionService;
import com.apiforge.backend.service.ApiRequestService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@WebMvcTest(ApiRequestController.class) @Import(GlobalExceptionHandler.class)
class BackendApplicationTests {
 @Autowired MockMvc mockMvc; @MockitoBean ApiRequestService requestService; @MockitoBean ApiRequestExecutionService executionService;
 @Test void createRequestValidatesInputAndReturnsCreatedResponse() throws Exception {
  when(requestService.createRequest(any())).thenReturn(sampleRequest());
  mockMvc.perform(post("/api/requests").contentType(MediaType.APPLICATION_JSON).content("""
   {"name":"Health check","method":"get","url":"https://example.com/health","headers":"{}","body":""}
   """ )).andExpect(status().isCreated()).andExpect(jsonPath("$.id").value(7)).andExpect(jsonPath("$.method").value("GET"));
 }
 @Test void invalidRequestReturnsFieldValidationDetails() throws Exception {
  mockMvc.perform(post("/api/requests").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"\",\"method\":\"TRACE\",\"url\":\"\"}" )).andExpect(status().isBadRequest()).andExpect(jsonPath("$.details.name").exists()).andExpect(jsonPath("$.details.method").exists());
 }
 @Test void executeRouteReturnsExternalResponse() throws Exception {
  when(executionService.executeSavedRequest(7L)).thenReturn(new ApiExecutionResponse(200, Map.of("content-type", List.of("application/json")), "{\"ok\":true}", 35, false));
  mockMvc.perform(post("/api/requests/7/execute")).andExpect(status().isOk()).andExpect(jsonPath("$.statusCode").value(200)).andExpect(jsonPath("$.responseTimeMs").value(35)).andExpect(jsonPath("$.body").value("{\"ok\":true}"));
 }
 @Test void executeTransientRouteAcceptsAnUnsavedRequest() throws Exception {
  when(executionService.executeTransientRequest(any())).thenReturn(new ApiExecutionResponse(204, Map.of(), "", 12, false));
  mockMvc.perform(post("/api/requests/execute").contentType(MediaType.APPLICATION_JSON).content("""
   {"name":"One-off check","method":"GET","url":"https://example.com/health","headers":"{}","body":""}
   """ )).andExpect(status().isOk()).andExpect(jsonPath("$.statusCode").value(204));
 }
 private ApiRequestResponse sampleRequest() { Instant now=Instant.parse("2026-01-01T00:00:00Z"); return new ApiRequestResponse(7L,"Health check","GET","https://example.com/health","{}","",now,now); }
}
