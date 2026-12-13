package com.apiforge.backend;

import com.apiforge.backend.repository.ApiCollectionRepository;
import com.apiforge.backend.repository.ApiCollectionRequestRepository;
import com.apiforge.backend.repository.ApiRequestRepository;
import com.apiforge.backend.repository.ApiUserRepository;
import com.apiforge.backend.service.ApiCollectionService;
import com.apiforge.backend.service.TestExecutionService;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ApiCollectionServiceTests {
    @Test
    void collectionOwnedByAnotherAccountIsReportedAsNotFound() {
        ApiCollectionRepository collections = mock(ApiCollectionRepository.class);
        when(collections.findByIdAndOwner_Id(10L, 99L)).thenReturn(Optional.empty());
        ApiCollectionService service = new ApiCollectionService(collections,
                mock(ApiCollectionRequestRepository.class), mock(ApiRequestRepository.class),
                mock(ApiUserRepository.class), mock(TestExecutionService.class));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> service.get(10L, 99L));

        assertEquals(404, exception.getStatusCode().value());
    }
}
