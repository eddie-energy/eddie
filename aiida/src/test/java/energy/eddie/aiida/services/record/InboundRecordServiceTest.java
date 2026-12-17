// SPDX-FileCopyrightText: 2025-2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.aiida.services.record;

import energy.eddie.aiida.errors.SecretLoadingException;
import energy.eddie.aiida.errors.auth.UnauthorizedException;
import energy.eddie.aiida.errors.permission.PermissionNotFoundException;
import energy.eddie.aiida.errors.record.InboundRecordNotFoundException;
import energy.eddie.aiida.errors.record.UnsupportedInboundRecordTransformationException;
import energy.eddie.aiida.models.datasource.mqtt.inbound.InboundDataSource;
import energy.eddie.aiida.models.datasource.mqtt.inbound.InboundProvisioningType;
import energy.eddie.aiida.models.permission.InboundMessageFormat;
import energy.eddie.aiida.models.permission.InboundPermission;
import energy.eddie.aiida.models.record.InboundRecord;
import energy.eddie.aiida.repositories.InboundPermissionRepository;
import energy.eddie.aiida.repositories.InboundRecordRepository;
import energy.eddie.aiida.services.record.transform.InboundPayloadTransformationService;
import energy.eddie.aiida.services.secrets.SecretsService;
import energy.eddie.api.agnostic.aiida.AiidaSchema;
import energy.eddie.cim.v1_12.StandardCodingSchemeTypeList;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static energy.eddie.aiida.models.permission.dataneed.LocalDataNeedTestData.inboundDataNeed;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InboundRecordServiceTest {
    private static final UUID DATA_SOURCE_ID = UUID.fromString("00000000-0000-0000-0000-000000000000");
    private static final UUID PERMISSION_ID = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final UUID USER_ID = UUID.fromString("00000000-0000-0000-0000-000000000003");
    private static final String ACCESS_CODE = "test-access-code";

    @Mock
    private InboundDataSource dataSource;

    @Mock
    private InboundRecordRepository inboundRecordRepository;
    @Mock
    private InboundPermissionRepository inboundPermissionRepository;
    @Mock
    private InboundPayloadTransformationService inboundPayloadTransformationService;
    @Mock
    private SecretsService secretsService;

    @InjectMocks
    private InboundRecordService inboundRecordService;
    private InboundPermission permission;

    @BeforeEach
    void setUp() throws SecretLoadingException {
        lenient().when(secretsService.loadSecret(ACCESS_CODE)).thenReturn(ACCESS_CODE);
        lenient().when(dataSource.inboundProvisioningType()).thenReturn(InboundProvisioningType.REST_API_TOKEN);

        permission = new InboundPermission(UUID.randomUUID(),
                                           StandardCodingSchemeTypeList.AUSTRIA_NATIONAL_CODING_SCHEME,
                                           PERMISSION_ID,
                                           "https://example.org",
                                           "token",
                                           USER_ID,
                                           inboundDataNeed(),
                                           "connection-id",
                                           Instant.parse("2026-01-01T00:00:00Z"),
                                           Instant.parse("2026-12-31T00:00:00Z"),
                                           Instant.parse("2026-01-01T00:00:00Z"));
        permission.setDataSource(dataSource);
    }

    @ParameterizedTest
    @EnumSource(value = InboundProvisioningType.class, names = {"REST_BEARER", "REST_API_TOKEN"})
    void testLatestRecord_returnsMappedRecordForRestProvisioning(InboundProvisioningType provisioningType)
            throws UnauthorizedException,
                   InboundRecordNotFoundException,
                   UnsupportedInboundRecordTransformationException,
                   SecretLoadingException {
        // Given
        var inboundRecord = inboundRecord();
        mockPermissionRepository();
        mockInboundRecordRepository(inboundRecord);
        when(inboundPayloadTransformationService.transform(inboundRecord, InboundMessageFormat.CIM_1_12))
                .thenReturn("mapped-payload");
        mockDataSource();
        when(dataSource.inboundProvisioningType()).thenReturn(provisioningType);

        // When
        var latestRecord = inboundRecordService.latestRecord(PERMISSION_ID,
                                                             ACCESS_CODE,
                                                             provisioningType);

        // Then
        assertEquals(DATA_SOURCE_ID, latestRecord.dataSourceId());
        assertEquals("mapped-payload", latestRecord.payload());
        assertEquals(AiidaSchema.MIN_MAX_ENVELOPE_CIM_V1_12, latestRecord.schema());
        assertEquals(InboundMessageFormat.CIM_1_12, latestRecord.messageFormat());
    }

    @Test
    void testLatestRecord_withWrongAccessCode_throwsException() {
        // Given
        mockPermissionRepository();
        when(dataSource.accessCode()).thenReturn(ACCESS_CODE);

        // When, Then
        assertThrows(UnauthorizedException.class,
                     () -> inboundRecordService.latestRecord(PERMISSION_ID,
                                                             "wrong",
                                                             InboundProvisioningType.REST_API_TOKEN));
    }

    @Test
    void testLatestRecord_withUnknownPermission_throwsUnauthorized() {
        // Given
        when(inboundPermissionRepository.findById(PERMISSION_ID)).thenReturn(Optional.empty());

        // When, Then
        assertThrows(UnauthorizedException.class,
                     () -> inboundRecordService.latestRecord(PERMISSION_ID,
                                                             ACCESS_CODE,
                                                             InboundProvisioningType.REST_API_TOKEN));
    }

    @Test
    void testLatestRecord_withoutDataSource_throwsInboundRecordNotFound() {
        // Given
        permission.setDataSource(null);
        when(inboundPermissionRepository.findByPermissionIdAndUserId(PERMISSION_ID, USER_ID))
                .thenReturn(Optional.of(permission));

        // When, Then
        assertThrows(InboundRecordNotFoundException.class,
                     () -> inboundRecordService.latestRecord(PERMISSION_ID, USER_ID));
    }

    @Test
    void testLatestRecord_withPermissionOfOtherUser_throwsPermissionNotFound() {
        // Given
        var otherUserId = UUID.randomUUID();
        when(inboundPermissionRepository.findByPermissionIdAndUserId(PERMISSION_ID, otherUserId))
                .thenReturn(Optional.empty());

        // When, Then
        assertThrows(PermissionNotFoundException.class,
                     () -> inboundRecordService.latestRecord(PERMISSION_ID, otherUserId));
        verifyNoInteractions(inboundRecordRepository);
    }

    @Test
    void testLatestRecord_withMissingRecord_throwsException() {
        // Given
        mockDataSource();
        mockPermissionRepository();

        // When, Then
        assertThrows(InboundRecordNotFoundException.class,
                     () -> inboundRecordService.latestRecord(PERMISSION_ID,
                                                             ACCESS_CODE,
                                                             InboundProvisioningType.REST_API_TOKEN));
    }

    private InboundRecord inboundRecord() {
        return new InboundRecord(
                Instant.now(),
                dataSource,
                AiidaSchema.MIN_MAX_ENVELOPE_CIM_V1_12,
                "test"
        );
    }

    @Test
    void testLatestRecord_withoutDataSource_throwsUnauthorized() {
        // Given
        permission.setDataSource(null);
        mockPermissionRepository();

        // When, Then
        assertThrows(UnauthorizedException.class,
                     () -> inboundRecordService.latestRecord(PERMISSION_ID,
                                                             ACCESS_CODE,
                                                             InboundProvisioningType.REST_API_TOKEN));
    }

    private void mockDataSource() {
        when(dataSource.id()).thenReturn(DATA_SOURCE_ID);
        when(dataSource.accessCode()).thenReturn(ACCESS_CODE);
    }

    private void mockPermissionRepository() {
        when(inboundPermissionRepository.findById(PERMISSION_ID)).thenReturn(Optional.of(permission));
    }

    private void mockInboundRecordRepository(InboundRecord inboundRecord) {
        when(inboundRecordRepository.findTopByDataSourceIdOrderByTimestampDesc(DATA_SOURCE_ID)).thenReturn(Optional.of(
                inboundRecord));
    }

    @ParameterizedTest
    @EnumSource(
            value = InboundProvisioningType.class,
            names = {"REST_BEARER", "MQTT_CLIENT", "MQTT_SERVER"}
    )
    void testLatestRecord_withWrongProvisioningType_throwsUnauthorized(InboundProvisioningType provisioningType) {
        // Given
        mockPermissionRepository();
        when(dataSource.inboundProvisioningType()).thenReturn(provisioningType);

        assertThrows(
                UnauthorizedException.class,
                () -> inboundRecordService.latestRecord(PERMISSION_ID,
                                                        ACCESS_CODE,
                                                        InboundProvisioningType.REST_API_TOKEN)
        );
    }
}
