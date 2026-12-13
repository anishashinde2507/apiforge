package com.apiforge.backend.service;

import com.apiforge.backend.dto.*;
import com.apiforge.backend.entity.ApiCollection;
import com.apiforge.backend.entity.ApiCollectionRequest;
import com.apiforge.backend.entity.ApiRequest;
import com.apiforge.backend.repository.ApiCollectionRepository;
import com.apiforge.backend.repository.ApiCollectionRequestRepository;
import com.apiforge.backend.repository.ApiRequestRepository;
import com.apiforge.backend.repository.ApiUserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class ApiCollectionService {
    private final ApiCollectionRepository collectionRepository;
    private final ApiCollectionRequestRepository itemRepository;
    private final ApiRequestRepository requestRepository;
    private final ApiUserRepository userRepository;
    private final TestExecutionService executionService;

    public ApiCollectionService(ApiCollectionRepository collectionRepository,
                                ApiCollectionRequestRepository itemRepository,
                                ApiRequestRepository requestRepository,
                                ApiUserRepository userRepository,
                                TestExecutionService executionService) {
        this.collectionRepository = collectionRepository;
        this.itemRepository = itemRepository;
        this.requestRepository = requestRepository;
        this.userRepository = userRepository;
        this.executionService = executionService;
    }

    @Transactional
    public ApiCollectionResponse create(ApiCollectionPayload payload, Long ownerId) {
        var owner = userRepository.findById(ownerId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authenticated user was not found"));
        ApiCollection collection = collectionRepository.save(
                new ApiCollection(payload.name().trim(), trimToNull(payload.description()), owner));
        return toResponse(collection);
    }

    @Transactional(readOnly = true)
    public List<ApiCollectionResponse> getAll(Long ownerId) {
        return collectionRepository.findAllByOwner_IdOrderByUpdatedAtDesc(ownerId).stream()
                .map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public ApiCollectionResponse get(Long id, Long ownerId) {
        return toResponse(findCollection(id, ownerId));
    }

    @Transactional
    public ApiCollectionResponse update(Long id, ApiCollectionPayload payload, Long ownerId) {
        ApiCollection collection = findCollection(id, ownerId);
        collection.update(payload.name().trim(), trimToNull(payload.description()));
        return toResponse(collectionRepository.save(collection));
    }

    @Transactional
    public void delete(Long id, Long ownerId) {
        ApiCollection collection = findCollection(id, ownerId);
        itemRepository.deleteAllByCollection_Id(id);
        collectionRepository.delete(collection);
    }

    @Transactional
    public ApiCollectionResponse addRequest(Long collectionId, Long requestId, Long ownerId) {
        ApiCollection collection = findCollection(collectionId, ownerId);
        ApiRequest request = findRequest(requestId, ownerId);
        if (itemRepository.existsByCollection_IdAndRequest_Id(collectionId, requestId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Request is already in this collection");
        }
        List<ApiCollectionRequest> current = itemRepository.findAllByCollection_IdOrderByPositionAsc(collectionId);
        int nextPosition = current.stream().mapToInt(ApiCollectionRequest::getPosition).max().orElse(-1) + 1;
        itemRepository.save(new ApiCollectionRequest(collection, request, nextPosition));
        return toResponse(collection);
    }

    @Transactional
    public ApiCollectionResponse removeRequest(Long collectionId, Long requestId, Long ownerId) {
        ApiCollection collection = findCollection(collectionId, ownerId);
        ApiCollectionRequest item = itemRepository.findByCollection_IdAndRequest_Id(collectionId, requestId)
                .orElseThrow(() -> notFound("Request is not in this collection"));
        itemRepository.delete(item);
        return toResponse(collection);
    }

    @Transactional
    public ApiCollectionResponse reorderRequests(Long collectionId, List<Long> requestIds, Long ownerId) {
        ApiCollection collection = findCollection(collectionId, ownerId);
        List<ApiCollectionRequest> items = itemRepository.findAllByCollection_IdOrderByPositionAsc(collectionId);
        List<Long> currentIds = items.stream().map(item -> item.getRequest().getId()).toList();
        if (requestIds.size() != currentIds.size()
                || requestIds.stream().distinct().count() != requestIds.size()
                || !requestIds.containsAll(currentIds)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Request order must contain each collection request exactly once");
        }
        var itemsByRequestId = items.stream().collect(java.util.stream.Collectors.toMap(
                item -> item.getRequest().getId(), item -> item));
        for (int position = 0; position < requestIds.size(); position++) {
            itemsByRequestId.get(requestIds.get(position)).setPosition(position);
        }
        itemRepository.saveAll(items);
        return toResponse(collection);
    }

    public CollectionExecutionResponse execute(Long collectionId, Long ownerId) {
        CollectionSnapshot snapshot = snapshot(collectionId, ownerId);
        List<CollectionExecutionItem> results = snapshot.requests().stream().map(request -> {
            try {
                ApiExecutionResponse execution = executionService.executeSavedRequest(
                        request.id(), ownerId, com.apiforge.backend.entity.ExecutionTrigger.COLLECTION);
                return new CollectionExecutionItem(request.id(), request.name(), request.position(),
                        execution.assertionsPassed(), execution, null);
            } catch (ResponseStatusException exception) {
                return new CollectionExecutionItem(request.id(), request.name(), request.position(), false, null,
                        exception.getReason() == null ? "Request execution failed" : exception.getReason());
            }
        }).toList();
        return new CollectionExecutionResponse(snapshot.id(), snapshot.name(), results);
    }

    @Transactional(readOnly = true)
    protected CollectionSnapshot snapshot(Long collectionId, Long ownerId) {
        ApiCollection collection = findCollection(collectionId, ownerId);
        List<CollectionRequestResponse> requests = itemRepository
                .findAllByCollection_IdOrderByPositionAsc(collectionId).stream()
                .map(CollectionRequestResponse::from).toList();
        return new CollectionSnapshot(collection.getId(), collection.getName(), requests);
    }

    private ApiCollectionResponse toResponse(ApiCollection collection) {
        List<CollectionRequestResponse> requests = itemRepository
                .findAllByCollection_IdOrderByPositionAsc(collection.getId()).stream()
                .map(CollectionRequestResponse::from).toList();
        return ApiCollectionResponse.from(collection, requests);
    }

    private ApiCollection findCollection(Long id, Long ownerId) {
        return collectionRepository.findByIdAndOwner_Id(id, ownerId)
                .orElseThrow(() -> notFound("Collection " + id + " was not found"));
    }

    private ApiRequest findRequest(Long id, Long ownerId) {
        return requestRepository.findByIdAndOwner_Id(id, ownerId)
                .orElseThrow(() -> notFound("API request " + id + " was not found"));
    }

    private ResponseStatusException notFound(String message) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, message);
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) return null;
        return value.trim();
    }

    private record CollectionSnapshot(Long id, String name, List<CollectionRequestResponse> requests) { }
}
