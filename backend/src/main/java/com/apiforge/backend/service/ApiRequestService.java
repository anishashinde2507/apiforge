package com.apiforge.backend.service;

import com.apiforge.backend.dto.ApiRequestPayload;
import com.apiforge.backend.dto.ApiRequestResponse;
import com.apiforge.backend.entity.ApiRequest;
import com.apiforge.backend.entity.ApiUser;
import com.apiforge.backend.entity.ApiAssertion;
import com.apiforge.backend.repository.ApiRequestRepository;
import com.apiforge.backend.repository.ApiUserRepository;
import com.apiforge.backend.repository.ApiCollectionRequestRepository;
import com.apiforge.backend.repository.ScheduledTestRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.JavaType;
import java.time.Duration;

import java.util.List;

@Service
public class ApiRequestService {
    private static final Logger log = LoggerFactory.getLogger(ApiRequestService.class);

    private final ApiRequestRepository repository;
    private final ApiUserRepository userRepository;
    private final ApiCollectionRequestRepository collectionRequestRepository;
    private final AssertionEvaluator assertionEvaluator;
    private final ScheduledTestRepository scheduledTestRepository;
    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;
    private final Duration cacheTtl;

    public ApiRequestService(ApiRequestRepository repository, ApiUserRepository userRepository,
                             ApiCollectionRequestRepository collectionRequestRepository,
                             AssertionEvaluator assertionEvaluator,
                             ScheduledTestRepository scheduledTestRepository,
                             StringRedisTemplate redis, ObjectMapper objectMapper,
                             @Value("${apiforge.cache.saved-request-ttl-seconds:300}") long cacheTtlSeconds) {
        this.repository = repository;
        this.userRepository = userRepository;
        this.collectionRequestRepository = collectionRequestRepository;
        this.assertionEvaluator = assertionEvaluator;
        this.scheduledTestRepository = scheduledTestRepository;
        this.redis = redis;
        this.objectMapper = objectMapper;
        this.cacheTtl = Duration.ofSeconds(Math.max(1, cacheTtlSeconds));
    }

    @Transactional
    public ApiRequestResponse createRequest(ApiRequestPayload payload, Long ownerId) {
        ApiRequest request = toEntity(payload, new ApiRequest());
        request.setOwner(findUser(ownerId));
        ApiRequestResponse response = ApiRequestResponse.from(repository.save(request));
        evictList(ownerId);
        return response;
    }

    @Transactional(readOnly = true)
    public List<ApiRequestResponse> getAllRequests(Long ownerId) {
        String key = listKey(ownerId);
        List<ApiRequestResponse> cached = readList(key);
        if (cached != null) return cached;
        List<ApiRequestResponse> responses = repository.findAllByOwner_IdOrderByUpdatedAtDesc(ownerId).stream()
                .map(ApiRequestResponse::from).toList();
        write(key, responses);
        return responses;
    }

    @Transactional(readOnly = true)
    public ApiRequestResponse getRequest(Long id, Long ownerId) {
        String key = itemKey(ownerId, id);
        ApiRequestResponse cached = readItem(key);
        if (cached != null) return cached;
        ApiRequestResponse response = ApiRequestResponse.from(findRequest(id, ownerId));
        write(key, response);
        return response;
    }

    @Transactional
    public ApiRequestResponse updateRequest(Long id, ApiRequestPayload payload, Long ownerId) {
        ApiRequest request = findRequest(id, ownerId);
        ApiRequestResponse response = ApiRequestResponse.from(repository.save(toEntity(payload, request)));
        evictRequest(ownerId, id);
        return response;
    }

    @Transactional
    public void deleteRequest(Long id, Long ownerId) {
        ApiRequest request = findRequest(id, ownerId);
        scheduledTestRepository.deleteAllByRequest_Id(id);
        collectionRequestRepository.deleteAllByRequest_Id(id);
        repository.delete(request);
        evictRequest(ownerId, id);
    }

    private ApiRequest findRequest(Long id, Long ownerId) {
        return repository.findByIdAndOwner_Id(id, ownerId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "API request " + id + " was not found"));
    }

    private ApiUser findUser(Long userId) {
        return userRepository.findById(userId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authenticated user was not found"));
    }

    private ApiRequest toEntity(ApiRequestPayload payload, ApiRequest request) {
        assertionEvaluator.validatePayloads(payload.assertions());
        request.setName(payload.name().trim());
        request.setMethod(payload.method().toUpperCase());
        request.setUrl(payload.url().trim());
        request.setHeaders(payload.headers());
        request.setBody(payload.body());
        var assertions = payload.assertions() == null ? List.<ApiAssertion>of() : payload.assertions().stream()
                .map(assertion -> new ApiAssertion(assertion.type(), assertion.path(), assertion.expectedValue()))
                .toList();
        request.replaceAssertions(assertions);
        return request;
    }

    private List<ApiRequestResponse> readList(String key) {
        try {
            String json = redis.opsForValue().get(key);
            if (json == null) return null;
            JavaType type = objectMapper.getTypeFactory().constructCollectionType(List.class, ApiRequestResponse.class);
            return objectMapper.readValue(json, type);
        } catch (RuntimeException exception) {
            log.warn("Saved-request cache read failed; using PostgreSQL", exception);
            return null;
        }
    }

    private ApiRequestResponse readItem(String key) {
        try {
            String json = redis.opsForValue().get(key);
            return json == null ? null : objectMapper.readValue(json, ApiRequestResponse.class);
        } catch (RuntimeException exception) {
            log.warn("Saved-request cache read failed; using PostgreSQL", exception);
            return null;
        }
    }

    private void write(String key, Object value) {
        try { redis.opsForValue().set(key, objectMapper.writeValueAsString(value), cacheTtl); }
        catch (RuntimeException exception) {
            log.warn("Saved-request cache write failed", exception);
        }
    }

    private void evictList(Long ownerId) { evict(listKey(ownerId)); }
    private void evictRequest(Long ownerId, Long id) { evictList(ownerId); evict(itemKey(ownerId, id)); }
    private void evict(String key) {
        Runnable eviction = () -> {
            try { redis.delete(key); }
            catch (DataAccessException exception) { log.warn("Saved-request cache eviction failed for key {}", key, exception); }
        };
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override public void afterCommit() { eviction.run(); }
            });
        } else eviction.run();
    }
    private String listKey(Long ownerId) { return "apiforge:saved-requests:list:" + ownerId; }
    private String itemKey(Long ownerId, Long id) { return "apiforge:saved-requests:item:" + ownerId + ":" + id; }
}
