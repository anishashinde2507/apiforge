package com.apiforge.backend.service;

import com.apiforge.backend.dto.ApiExecutionResponse;
import com.apiforge.backend.dto.ApiRequestPayload;
import com.apiforge.backend.entity.ApiRequest;
import com.apiforge.backend.entity.ApiAssertion;
import com.apiforge.backend.repository.ApiRequestRepository;
import org.apache.hc.client5.http.classic.methods.HttpUriRequestBase;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.CloseableHttpResponse;
import org.apache.hc.core5.http.ContentType;
import org.apache.hc.core5.http.Header;
import org.apache.hc.core5.http.HttpEntity;
import org.apache.hc.core5.http.io.entity.ByteArrayEntity;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.InputStream;
import java.net.SocketTimeoutException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class ApiRequestExecutionService {

    private static final Set<String> FORBIDDEN_REQUEST_HEADERS = Set.of(
            "host", "content-length", "transfer-encoding", "connection", "keep-alive", "te", "trailer",
            "upgrade", "proxy-authorization", "proxy-connection", "expect");
    private static final Set<String> ALLOWED_METHODS = Set.of("GET", "POST", "PUT", "PATCH", "DELETE");
    private static final int MAX_HEADER_COUNT = 100;
    private static final int MAX_HEADER_BYTES = 65536;

    private final ApiRequestRepository repository;
    private final CloseableHttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final DestinationPolicy destinationPolicy;
    private final AssertionEvaluator assertionEvaluator;
    private final int maxRequestBodyBytes;
    private final int maxResponseBodyBytes;

    public ApiRequestExecutionService(ApiRequestRepository repository, CloseableHttpClient httpClient,
                                      ObjectMapper objectMapper, DestinationPolicy destinationPolicy,
                                      AssertionEvaluator assertionEvaluator,
                                      @Value("${apiforge.execution.max-request-body-bytes:1048576}") int maxRequestBodyBytes,
                                      @Value("${apiforge.execution.max-response-body-bytes:1048576}") int maxResponseBodyBytes) {
        this.repository = repository;
        this.httpClient = httpClient;
        this.objectMapper = objectMapper;
        this.destinationPolicy = destinationPolicy;
        this.assertionEvaluator = assertionEvaluator;
        this.maxRequestBodyBytes = requireBodyLimit(maxRequestBodyBytes, "request");
        this.maxResponseBodyBytes = requireBodyLimit(maxResponseBodyBytes, "response");
    }

    public ApiExecutionResponse executeSavedRequest(Long id, Long ownerId) {
        ApiRequest savedRequest = repository.findByIdAndOwner_Id(id, ownerId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "API request " + id + " was not found"));
        return execute(savedRequest);
    }

    public ApiExecutionResponse executeTransientRequest(ApiRequestPayload payload) {
        assertionEvaluator.validatePayloads(payload.assertions());
        ApiRequest request = new ApiRequest();
        request.setName(payload.name());
        request.setMethod(payload.method());
        request.setUrl(payload.url());
        request.setHeaders(payload.headers());
        request.setBody(payload.body());
        if (payload.assertions() != null) {
            request.replaceAssertions(payload.assertions().stream()
                    .map(assertion -> new ApiAssertion(assertion.type(), assertion.path(), assertion.expectedValue()))
                    .toList());
        }
        return execute(request);
    }

    private ApiExecutionResponse execute(ApiRequest apiRequest) {
        if (apiRequest.getUrl() == null || apiRequest.getMethod() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Saved request is missing a URL or method");
        }
        String method = apiRequest.getMethod().toUpperCase(Locale.ROOT);
        if (!ALLOWED_METHODS.contains(method)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Saved request method is not supported");
        }
        URI uri = destinationPolicy.validateUrl(apiRequest.getUrl());
        Map<String, String> headers = parseHeaders(apiRequest.getHeaders());
        String body = apiRequest.getBody() == null ? "" : apiRequest.getBody();
        byte[] requestBody = body.getBytes(StandardCharsets.UTF_8);
        if (requestBody.length > maxRequestBodyBytes) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE,
                    "Request body exceeds the " + maxRequestBodyBytes + " byte limit");
        }

        HttpUriRequestBase request = new HttpUriRequestBase(method, uri);
        ContentType contentType = contentType(headers.entrySet().stream()
                .filter(entry -> entry.getKey().equalsIgnoreCase("content-type"))
                .map(Map.Entry::getValue).findFirst().orElse(null));
        if (hasBody(method) && !body.isEmpty()) {
            request.setEntity(new ByteArrayEntity(requestBody, contentType));
        }
        headers.forEach((name, value) -> {
            if (!name.equalsIgnoreCase("content-type")) {
                request.addHeader(name, value);
            }
        });

        long start = System.nanoTime();
        try (CloseableHttpResponse response = httpClient.execute(request)) {
            HttpEntity entity = response.getEntity();
            ReadResult readResult = readBody(entity, maxResponseBodyBytes);
            long elapsedMs = (System.nanoTime() - start) / 1_000_000;
            ApiExecutionResponse responseResult = new ApiExecutionResponse(response.getCode(),
                    responseHeaders(response.getHeaders()), new String(readResult.bytes(), StandardCharsets.UTF_8),
                    elapsedMs, readResult.truncated(), List.of(), true);
            List<com.apiforge.backend.dto.AssertionResult> results = assertionEvaluator.evaluate(
                    apiRequest.getAssertions(), responseResult);
            boolean assertionsPassed = results.stream().allMatch(com.apiforge.backend.dto.AssertionResult::passed);
            return new ApiExecutionResponse(responseResult.statusCode(), responseResult.headers(), responseResult.body(),
                    responseResult.responseTimeMs(), responseResult.bodyTruncated(), results, assertionsPassed);
        } catch (SocketTimeoutException exception) {
            throw new ResponseStatusException(HttpStatus.GATEWAY_TIMEOUT,
                    "The external API request timed out");
        } catch (IOException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Could not connect to the external API");
        }
    }

    private Map<String, String> parseHeaders(String json) {
        if (json == null || json.isBlank()) {
            return Map.of();
        }
        final Map<String, String> headers;
        try {
            headers = objectMapper.readValue(json, new TypeReference<>() { });
        } catch (RuntimeException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Saved headers must be a JSON object with string values");
        }
        if (headers == null || headers.size() > MAX_HEADER_COUNT) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Too many request headers");
        }
        if (headers.entrySet().stream().anyMatch(entry -> entry.getKey() == null || entry.getValue() == null)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Request headers must have non-null names and values");
        }
        long uniqueHeaderNames = headers.keySet().stream().map(name -> name.toLowerCase(Locale.ROOT)).distinct().count();
        if (uniqueHeaderNames != headers.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Request headers contain duplicate names with different casing");
        }
        int totalHeaderBytes = headers.entrySet().stream()
                .mapToInt(entry -> entry.getKey().getBytes(StandardCharsets.UTF_8).length
                        + entry.getValue().getBytes(StandardCharsets.UTF_8).length)
                .sum();
        if (totalHeaderBytes > MAX_HEADER_BYTES) {
            throw new ResponseStatusException(HttpStatus.REQUEST_HEADER_FIELDS_TOO_LARGE,
                    "Request headers exceed the 64 KiB limit");
        }
        headers.forEach((name, value) -> {
            if (name == null || value == null || !name.matches("[!#$%&'*+.^_`|~0-9A-Za-z-]+")
                    || value.contains("\r") || value.contains("\n")
                    || isForbiddenHeader(name)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Request contains an invalid or restricted header");
            }
        });
        return headers;
    }

    private boolean isForbiddenHeader(String name) {
        String normalized = name.toLowerCase(Locale.ROOT);
        return FORBIDDEN_REQUEST_HEADERS.contains(normalized) || normalized.startsWith("proxy-");
    }

    private int requireBodyLimit(int value, String direction) {
        if (value < 1 || value > 10 * 1024 * 1024) {
            throw new IllegalArgumentException("API execution " + direction + " body limit must be between 1 byte and 10 MiB");
        }
        return value;
    }

    private ContentType contentType(String value) {
        if (value == null || value.isBlank()) {
            return ContentType.APPLICATION_JSON;
        }
        try {
            return ContentType.parse(value);
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Content-Type header is invalid");
        }
    }

    private boolean hasBody(String method) {
        return Set.of("POST", "PUT", "PATCH", "DELETE").contains(method.toUpperCase(Locale.ROOT));
    }

    private ReadResult readBody(HttpEntity entity, int limitBytes) throws IOException {
        if (entity == null) {
            return new ReadResult(new byte[0], false);
        }
        try (InputStream input = entity.getContent()) {
            byte[] bytes = input.readNBytes(limitBytes + 1);
            boolean truncated = bytes.length > limitBytes;
            if (truncated) {
                byte[] limited = new byte[limitBytes];
                System.arraycopy(bytes, 0, limited, 0, limitBytes);
                bytes = limited;
            }
            return new ReadResult(bytes, truncated);
        }
    }

    private Map<String, List<String>> responseHeaders(Header[] responseHeaders) {
        Map<String, List<String>> result = new LinkedHashMap<>();
        for (Header header : responseHeaders) {
            result.computeIfAbsent(header.getName(), ignored -> new ArrayList<>()).add(header.getValue());
        }
        result.replaceAll((name, values) -> List.copyOf(values));
        return Map.copyOf(result);
    }

    private record ReadResult(byte[] bytes, boolean truncated) { }
}
