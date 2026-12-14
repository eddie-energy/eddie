// SPDX-FileCopyrightText: 2025-2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.aiida.services.record;

import energy.eddie.aiida.aggregator.InboundAggregator;
import energy.eddie.aiida.dtos.record.InboundRecordDto;
import energy.eddie.aiida.dtos.record.LatestDataSourceRecordDto;
import energy.eddie.aiida.errors.auth.InvalidUserException;
import energy.eddie.aiida.errors.datasource.DataSourceNotFoundException;
import energy.eddie.aiida.errors.permission.LatestPermissionRecordNotFoundException;
import energy.eddie.aiida.errors.permission.PermissionNotFoundException;
import energy.eddie.aiida.errors.record.InboundRecordNotFoundException;
import energy.eddie.aiida.errors.record.LatestAiidaRecordNotFoundException;
import energy.eddie.aiida.errors.record.UnsupportedInboundRecordTransformationException;
import energy.eddie.aiida.models.datasource.DataSource;
import energy.eddie.aiida.models.datasource.mqtt.inbound.InboundDataSource;
import energy.eddie.aiida.models.permission.InboundMessageFormat;
import energy.eddie.aiida.models.permission.InboundPermission;
import energy.eddie.aiida.models.permission.OutboundPermission;
import energy.eddie.aiida.models.record.*;
import energy.eddie.aiida.repositories.AiidaRecordRepository;
import energy.eddie.aiida.repositories.PermissionRepository;
import energy.eddie.aiida.services.AuthService;
import energy.eddie.aiida.services.DataSourceService;
import energy.eddie.api.agnostic.aiida.AiidaAsset;
import energy.eddie.api.agnostic.aiida.AiidaSchema;
import energy.eddie.api.agnostic.aiida.ObisCode;
import energy.eddie.api.agnostic.aiida.UnitOfMeasurement;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;
import reactor.core.publisher.Flux;
import reactor.test.StepVerifier;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LatestRecordServiceTest {
    private static final UUID DATA_SOURCE_ID = UUID.fromString("4211ea05-d4ab-48ff-8613-8f4791a56606");
    private static final UUID PERMISSION_ID = UUID.fromString("5211ea05-d4ab-48ff-8613-8f4791a56606");
    private static final UUID USER_ID = UUID.fromString("6211ea05-d4ab-48ff-8613-8f4791a56606");
    private static final String TOPIC = "test/topic";
    private static final String SERVER_URI = "mqtt://test.server.com";
    private static final String PAYLOAD = "test-payload-data";
    private static final Instant TIMESTAMP = Instant.parse("2024-01-15T10:30:00Z");

    @Mock
    private AiidaRecordRepository repository;
    @Mock
    private PermissionLatestRecordMap permissionLatestRecordMap;
    @Mock
    private InboundRecordService inboundRecordService;
    @Mock
    private PermissionRepository permissionRepository;
    @Mock
    private InboundAggregator inboundAggregator;
    @Mock
    private AuthService authService;
    @Mock
    private DataSourceService dataSourceService;

    @InjectMocks
    private LatestRecordService aiidaRecordService;

    @Test
    void latestAiidaRecord_shouldReturnLatestRecord_whenFound() throws LatestAiidaRecordNotFoundException, DataSourceNotFoundException, InvalidUserException {
        // Given
        var aiidaRecord = mock(AiidaRecord.class);
        var dataSource = mock(DataSource.class);

        var value = new AiidaRecordValue(
                "my-raw-tag",
                ObisCode.POSITIVE_ACTIVE_ENERGY,
                "0.0255",
                UnitOfMeasurement.KILO_WATT,
                "25.5",
                UnitOfMeasurement.WATT
        );

        when(aiidaRecord.timestamp()).thenReturn(TIMESTAMP);
        when(aiidaRecord.dataSource()).thenReturn(dataSource);
        when(aiidaRecord.aiidaRecordValues()).thenReturn(List.of(value));

        when(dataSource.id()).thenReturn(DATA_SOURCE_ID);
        when(dataSource.asset()).thenReturn(AiidaAsset.SUBMETER);
        when(dataSource.name()).thenReturn("datasource");

        when(repository.findFirstByDataSourceIdOrderByIdDesc(DATA_SOURCE_ID))
                .thenReturn(Optional.of(aiidaRecord));

        // When
        var result = aiidaRecordService.latestDataSourceRecord(DATA_SOURCE_ID);

        // Then
        assertEquals(TIMESTAMP, result.timestamp());
        assertEquals("datasource", result.name());
        assertEquals(AiidaAsset.SUBMETER, result.asset());
        assertEquals(DATA_SOURCE_ID, result.dataSourceId());
        assertEquals(value.toDto(), result.aiidaRecordValues().getFirst());
    }

    @Test
    void latestAiidaRecord_shouldThrow_whenRecordNotFound() {
        when(repository.findFirstByDataSourceIdOrderByIdDesc(DATA_SOURCE_ID))
                .thenReturn(Optional.empty());

        var exception = assertThrows(LatestAiidaRecordNotFoundException.class, () ->
                aiidaRecordService.latestDataSourceRecord(DATA_SOURCE_ID)
        );

        assertTrue(exception.getMessage().contains(DATA_SOURCE_ID.toString()));
        verify(repository, times(1)).findFirstByDataSourceIdOrderByIdDesc(DATA_SOURCE_ID);
    }

    @Test
    void latestAiidaRecords_shouldReturnLatestRecords_whenFound() throws LatestAiidaRecordNotFoundException, DataSourceNotFoundException, InvalidUserException {
        int nRecords = 5;

        var timestamps = new Instant[]{
                TIMESTAMP,
                Instant.parse("2026-01-15T10:29:00Z"),
                Instant.parse("2026-01-15T10:28:00Z"),
                Instant.parse("2026-01-15T10:27:00Z"),
                Instant.parse("2026-01-15T10:26:00Z")
        };

        var aiidaRecords = new AiidaRecord[nRecords];
        var expectedDtos = new LatestDataSourceRecordDto[nRecords];

        for (int i = 0; i < nRecords; i++) {
            var aiidaRecord = mock(AiidaRecord.class);
            var dataSource = mock(DataSource.class);

            var value = new AiidaRecordValue(
                    "my-raw-tag",
                    ObisCode.POSITIVE_ACTIVE_ENERGY,
                    "0.0255",
                    UnitOfMeasurement.KILO_WATT,
                    "25.5",
                    UnitOfMeasurement.WATT
            );

            when(aiidaRecord.timestamp()).thenReturn(timestamps[i]);
            when(aiidaRecord.dataSource()).thenReturn(dataSource);
            when(aiidaRecord.aiidaRecordValues()).thenReturn(List.of(value));

            when(dataSource.id()).thenReturn(DATA_SOURCE_ID);
            when(dataSource.asset()).thenReturn(AiidaAsset.SUBMETER);
            when(dataSource.name()).thenReturn("datasource%d".formatted(i + 1));

            aiidaRecords[i] = aiidaRecord;
            var expectedDto = new LatestDataSourceRecordDto(timestamps[i],
                                                            "datasource%d".formatted(i + 1),
                                                            AiidaAsset.SUBMETER,
                                                            DATA_SOURCE_ID,
                                                            List.of(value.toDto()));
            expectedDtos[i] = expectedDto;
        }

        when(repository.findByDataSourceIdOrderByTimestampDesc(DATA_SOURCE_ID, Pageable.ofSize(nRecords)))
                .thenReturn(List.of(aiidaRecords));

        var resultList = aiidaRecordService.latestDataSourceRecords(DATA_SOURCE_ID, nRecords);

        verify(repository, times(1)).findByDataSourceIdOrderByTimestampDesc(DATA_SOURCE_ID, Pageable.ofSize(nRecords));

        for (int i = 0; i < nRecords; i++) {
            assertEquals(expectedDtos[i], resultList.get(i));
        }
    }

    @Test
    void latestAiidaRecords_shouldThrow_whenRecordNotFound() {
        when(repository.findByDataSourceIdOrderByTimestampDesc(DATA_SOURCE_ID, Pageable.ofSize(3)))
                .thenReturn(List.of());

        var exception = assertThrows(LatestAiidaRecordNotFoundException.class, () ->
                aiidaRecordService.latestDataSourceRecords(DATA_SOURCE_ID, 3)
        );

        assertTrue(exception.getMessage().contains(DATA_SOURCE_ID.toString()));
        verify(repository, times(1)).findByDataSourceIdOrderByTimestampDesc(DATA_SOURCE_ID, Pageable.ofSize(3));
    }

    @Test
    void latestAiidaRecords_shouldThrow_whenDataSourceOfOtherUser() throws DataSourceNotFoundException, InvalidUserException {
        when(dataSourceService.dataSourceByIdOrThrow(DATA_SOURCE_ID))
                .thenThrow(new DataSourceNotFoundException(DATA_SOURCE_ID));

        assertThrows(DataSourceNotFoundException.class,
                     () -> aiidaRecordService.latestDataSourceRecord(DATA_SOURCE_ID));
        assertThrows(DataSourceNotFoundException.class,
                     () -> aiidaRecordService.latestDataSourceRecords(DATA_SOURCE_ID, 3));
        verifyNoInteractions(repository);
    }

    @Test
    void latestOutboundPermissionRecord_shouldReturnLatestRecord_whenFound() throws LatestPermissionRecordNotFoundException, PermissionNotFoundException, InvalidUserException {
        givenOutboundPermissionOfCurrentUser();
        var permissionRecord = mock(PermissionLatestRecord.class);
        var latestSchema1 = new LatestRecordSchema(TIMESTAMP, "message1");
        var latestSchema2 = new LatestRecordSchema(TIMESTAMP.plusSeconds(10), "message2");
        var messages = new java.util.concurrent.ConcurrentHashMap<AiidaSchema, LatestRecordSchema>();
        messages.put(AiidaSchema.SMART_METER_P1_CIM_V1_04, latestSchema1);
        messages.put(AiidaSchema.SMART_METER_P1_RAW, latestSchema2);

        when(permissionRecord.topic()).thenReturn(TOPIC);
        when(permissionRecord.serverUri()).thenReturn(SERVER_URI);
        when(permissionRecord.messages()).thenReturn(messages);
        when(permissionLatestRecordMap.get(PERMISSION_ID))
                .thenReturn(Optional.of(permissionRecord));

        var result = aiidaRecordService.latestOutboundPermissionRecord(PERMISSION_ID);

        assertNotNull(result);
        assertEquals(PERMISSION_ID, result.permissionId());
        assertEquals(TOPIC, result.topic());
        assertEquals(SERVER_URI, result.serverUri());
        assertEquals(2, result.messages().size());

        verify(permissionLatestRecordMap, times(1)).get(PERMISSION_ID);
    }

    @Test
    void latestOutboundPermissionRecord_shouldThrow_whenPermissionNotFound() throws InvalidUserException {
        givenOutboundPermissionOfCurrentUser();
        when(permissionLatestRecordMap.get(PERMISSION_ID))
                .thenReturn(Optional.empty());

        var exception = assertThrows(LatestPermissionRecordNotFoundException.class, () ->
                aiidaRecordService.latestOutboundPermissionRecord(PERMISSION_ID)
        );

        assertTrue(exception.getMessage().contains(PERMISSION_ID.toString()));
        verify(permissionLatestRecordMap, times(1)).get(PERMISSION_ID);
    }

    @Test
    void latestOutboundPermissionRecord_shouldHandleEmptyMessages() throws LatestPermissionRecordNotFoundException, PermissionNotFoundException, InvalidUserException {
        givenOutboundPermissionOfCurrentUser();
        var permissionRecord = mock(PermissionLatestRecord.class);
        var emptyMessages = new java.util.concurrent.ConcurrentHashMap<AiidaSchema, LatestRecordSchema>();

        when(permissionRecord.topic()).thenReturn(TOPIC);
        when(permissionRecord.serverUri()).thenReturn(SERVER_URI);
        when(permissionRecord.messages()).thenReturn(emptyMessages);
        when(permissionLatestRecordMap.get(PERMISSION_ID))
                .thenReturn(Optional.of(permissionRecord));

        var result = aiidaRecordService.latestOutboundPermissionRecord(PERMISSION_ID);

        assertNotNull(result);
        assertEquals(PERMISSION_ID, result.permissionId());
        assertEquals(TOPIC, result.topic());
        assertEquals(SERVER_URI, result.serverUri());
        assertEquals(0, result.messages().size());

        verify(permissionLatestRecordMap, times(1)).get(PERMISSION_ID);
    }

    @Test
    void latestOutboundPermissionRecord_shouldThrow_whenPermissionOfOtherUser() throws InvalidUserException {
        when(authService.getCurrentUserId()).thenReturn(USER_ID);
        when(permissionRepository.existsByPermissionIdAndUserId(PERMISSION_ID, USER_ID)).thenReturn(false);

        assertThrows(PermissionNotFoundException.class,
                     () -> aiidaRecordService.latestOutboundPermissionRecord(PERMISSION_ID));
        verifyNoInteractions(permissionLatestRecordMap);
    }

    @Test
    void latestInboundPermissionRecord_shouldReturnLatestRecord_whenFound()
            throws PermissionNotFoundException, InvalidUserException,
                   InboundRecordNotFoundException, UnsupportedInboundRecordTransformationException {
        when(authService.getCurrentUserId()).thenReturn(USER_ID);
        var inboundRecord = mock(InboundRecordDto.class);
        when(inboundRecord.timestamp()).thenReturn(TIMESTAMP);
        when(inboundRecord.dataSourceId()).thenReturn(DATA_SOURCE_ID);
        when(inboundRecord.messageFormat()).thenReturn(InboundMessageFormat.OPENADR_3_1);
        when(inboundRecord.payload()).thenReturn(PAYLOAD);

        when(inboundRecordService.latestRecord(PERMISSION_ID, USER_ID))
                .thenReturn(inboundRecord);

        var result = aiidaRecordService.latestInboundPermissionRecord(PERMISSION_ID);

        assertNotNull(result);
        assertEquals(TIMESTAMP, result.timestamp());
        assertEquals(DATA_SOURCE_ID, result.dataSourceId());
        assertEquals(InboundMessageFormat.OPENADR_3_1, result.messageFormat());
        assertEquals(PAYLOAD, result.payload());

        verify(inboundRecordService, times(1)).latestRecord(PERMISSION_ID, USER_ID);
    }

    @Test
    void latestInboundPermissionRecord_shouldPropagatePermissionNotFoundException()
            throws PermissionNotFoundException, InvalidUserException,
                   InboundRecordNotFoundException, UnsupportedInboundRecordTransformationException {
        when(authService.getCurrentUserId()).thenReturn(USER_ID);
        when(inboundRecordService.latestRecord(PERMISSION_ID, USER_ID))
                .thenThrow(new PermissionNotFoundException(PERMISSION_ID));

        assertThrows(PermissionNotFoundException.class, () ->
                aiidaRecordService.latestInboundPermissionRecord(PERMISSION_ID)
        );

        verify(inboundRecordService, times(1)).latestRecord(PERMISSION_ID, USER_ID);
    }

    @Test
    void latestInboundPermissionRecord_shouldPropagateInboundRecordNotFoundException()
            throws PermissionNotFoundException, InvalidUserException,
                   InboundRecordNotFoundException, UnsupportedInboundRecordTransformationException {
        when(authService.getCurrentUserId()).thenReturn(USER_ID);
        when(inboundRecordService.latestRecord(PERMISSION_ID, USER_ID))
                .thenThrow(new InboundRecordNotFoundException(UUID.randomUUID()));

        assertThrows(InboundRecordNotFoundException.class, () ->
                aiidaRecordService.latestInboundPermissionRecord(PERMISSION_ID)
        );

        verify(inboundRecordService, times(1)).latestRecord(PERMISSION_ID, USER_ID);
    }

    @Test
    void lastMessageStream_shouldStreamEventsForBothInboundAndOutboundPermissions_belongingToCurrentUser()
            throws InvalidUserException {
        var inboundPermissionId = UUID.randomUUID();

        var outboundPermission = mock(OutboundPermission.class);
        when(outboundPermission.id()).thenReturn(PERMISSION_ID);

        var inboundPermission = mock(InboundPermission.class);
        var inboundDataSource = mock(InboundDataSource.class);
        when(inboundDataSource.id()).thenReturn(DATA_SOURCE_ID);
        when(inboundPermission.id()).thenReturn(inboundPermissionId);
        when(inboundPermission.dataSource()).thenReturn(inboundDataSource);

        when(authService.getCurrentUserId()).thenReturn(USER_ID);
        when(permissionRepository.findByUserIdOrderByGrantTimeDescRevokeTimeDesc(USER_ID))
                .thenReturn(List.of(outboundPermission, inboundPermission));
        when(permissionLatestRecordMap.lastMessageStream(PERMISSION_ID))
                .thenReturn(Flux.just(TIMESTAMP));

        var matchingRecord = mock(InboundRecord.class);
        var matchingRecordDataSource = mock(InboundDataSource.class);
        when(matchingRecordDataSource.id()).thenReturn(DATA_SOURCE_ID);
        when(matchingRecord.dataSource()).thenReturn(matchingRecordDataSource);
        when(matchingRecord.timestamp()).thenReturn(TIMESTAMP.plusSeconds(10));
        when(inboundAggregator.inboundRecordFlux()).thenReturn(Flux.just(matchingRecord));

        var result = aiidaRecordService.lastMessageStream();

        StepVerifier.create(result)
                    .recordWith(java.util.ArrayList::new)
                    .expectNextCount(2)
                    .consumeRecordedWith(events -> assertTrue(events.stream().anyMatch(
                            event -> event.permissionId().equals(PERMISSION_ID) && event.timestamp().equals(TIMESTAMP))
                                                              && events.stream().anyMatch(
                            event -> event.permissionId().equals(inboundPermissionId)
                                     && event.timestamp().equals(TIMESTAMP.plusSeconds(10)))))
                    .verifyComplete();
    }

    @Test
    void lastMessageStream_shouldFilterOutInboundRecordsFromDataSourcesNotBelongingToCurrentUser()
            throws InvalidUserException {
        var otherDataSourceId = UUID.randomUUID();
        var permission = mock(InboundPermission.class);
        var dataSource = mock(InboundDataSource.class);
        when(dataSource.id()).thenReturn(DATA_SOURCE_ID);
        when(permission.id()).thenReturn(PERMISSION_ID);
        when(permission.dataSource()).thenReturn(dataSource);

        when(authService.getCurrentUserId()).thenReturn(USER_ID);
        when(permissionRepository.findByUserIdOrderByGrantTimeDescRevokeTimeDesc(USER_ID))
                .thenReturn(List.of(permission));

        var matchingRecord = mock(InboundRecord.class);
        var matchingRecordDataSource = mock(InboundDataSource.class);
        when(matchingRecordDataSource.id()).thenReturn(DATA_SOURCE_ID);
        when(matchingRecord.dataSource()).thenReturn(matchingRecordDataSource);
        when(matchingRecord.timestamp()).thenReturn(TIMESTAMP);

        var otherUsersRecord = mock(InboundRecord.class);
        var otherUsersRecordDataSource = mock(InboundDataSource.class);
        when(otherUsersRecordDataSource.id()).thenReturn(otherDataSourceId);
        when(otherUsersRecord.dataSource()).thenReturn(otherUsersRecordDataSource);

        when(inboundAggregator.inboundRecordFlux()).thenReturn(Flux.just(otherUsersRecord, matchingRecord));

        var result = aiidaRecordService.lastMessageStream();

        StepVerifier.create(result)
                    .expectNextMatches(event -> event.permissionId().equals(PERMISSION_ID)
                                                && event.timestamp().equals(TIMESTAMP))
                    .verifyComplete();
        verifyNoInteractions(permissionLatestRecordMap);
    }

    @Test
    void lastMessageStream_shouldSkipInboundPermissionsWithNoDataSource() throws InvalidUserException {
        var permission = mock(InboundPermission.class);
        when(permission.dataSource()).thenReturn(null);

        when(authService.getCurrentUserId()).thenReturn(USER_ID);
        when(permissionRepository.findByUserIdOrderByGrantTimeDescRevokeTimeDesc(USER_ID))
                .thenReturn(List.of(permission));
        when(inboundAggregator.inboundRecordFlux()).thenReturn(Flux.empty());

        var result = aiidaRecordService.lastMessageStream();

        StepVerifier.create(result).verifyComplete();
    }

    @Test
    void lastMessageStream_shouldThrow_whenNoAuthenticatedUser() throws InvalidUserException {
        when(authService.getCurrentUserId()).thenThrow(new InvalidUserException());

        assertThrows(InvalidUserException.class, () -> aiidaRecordService.lastMessageStream());

        verifyNoInteractions(permissionRepository);
    }

    private void givenOutboundPermissionOfCurrentUser() throws InvalidUserException {
        when(authService.getCurrentUserId()).thenReturn(USER_ID);
        when(permissionRepository.existsByPermissionIdAndUserId(PERMISSION_ID, USER_ID)).thenReturn(true);
    }
}
