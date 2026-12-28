// SPDX-FileCopyrightText: 2024-2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.regionconnector.aiida.services;

import energy.eddie.api.agnostic.Granularity;
import energy.eddie.api.agnostic.aiida.AiidaSchema;
import energy.eddie.api.agnostic.aiida.mqtt.MqttDto;
import energy.eddie.api.agnostic.data.needs.*;
import energy.eddie.api.agnostic.process.model.PermissionStateTransitionException;
import energy.eddie.api.agnostic.process.model.events.PermissionEvent;
import energy.eddie.api.cim.config.PlainCommonInformationModelConfiguration;
import energy.eddie.cim.agnostic.PermissionProcessStatus;
import energy.eddie.cim.v0_82.vhd.CodingSchemeTypeList;
import energy.eddie.cim.v1_12.StandardStatusTypeList;
import energy.eddie.cim.v1_12.rpmd.*;
import energy.eddie.dataneeds.duration.RelativeDuration;
import energy.eddie.dataneeds.exceptions.DataNeedNotFoundException;
import energy.eddie.dataneeds.exceptions.UnsupportedDataNeedException;
import energy.eddie.dataneeds.needs.AccountingPointDataNeed;
import energy.eddie.dataneeds.needs.ValidatedHistoricalDataDataNeed;
import energy.eddie.dataneeds.needs.aiida.AiidaDataNeed;
import energy.eddie.dataneeds.needs.aiida.InboundAiidaDataNeed;
import energy.eddie.dataneeds.needs.aiida.OutboundAiidaDataNeed;
import energy.eddie.dataneeds.services.DataNeedsService;
import energy.eddie.regionconnector.aiida.config.AiidaConfiguration;
import energy.eddie.regionconnector.aiida.dtos.PermissionRequestForCreation;
import energy.eddie.regionconnector.aiida.exceptions.CredentialsAlreadyExistException;
import energy.eddie.regionconnector.aiida.exceptions.DataNeedMalformedException;
import energy.eddie.regionconnector.aiida.permission.request.AiidaPermissionRequest;
import energy.eddie.regionconnector.aiida.permission.request.events.AiidaIdReceivedEvent;
import energy.eddie.regionconnector.aiida.permission.request.events.AiidaStatusUpdateEvent;
import energy.eddie.regionconnector.aiida.permission.request.events.FailedToTerminateEvent;
import energy.eddie.regionconnector.aiida.permission.request.events.MqttCredentialsCreatedEvent;
import energy.eddie.regionconnector.aiida.permission.request.persistence.AiidaPermissionRequestViewRepository;
import energy.eddie.regionconnector.shared.event.sourcing.Outbox;
import energy.eddie.regionconnector.shared.exceptions.PermissionNotFoundException;
import energy.eddie.regionconnector.shared.security.JwtUtil;
import nl.altindag.log.LogCaptor;
import org.eclipse.paho.mqttv5.common.MqttException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationContext;
import reactor.core.publisher.Sinks;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.*;
import java.util.stream.Stream;

import static energy.eddie.cim.agnostic.PermissionProcessStatus.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.test.util.ReflectionTestUtils.setField;

@ExtendWith(MockitoExtension.class)
class AiidaPermissionServiceTest {
    private static final String REASON = "Some reason";
    private static final String HANDSHAKE_URL = "http://localhost:8080/region-connectors/aiida/permission-request/{permissionId}";
    private final String connectionId = "testConnId";
    private final String dataNeedId = "testDataNeedId";
    private final String meterId = "meter-123";
    private final String permissionId = "10000000-0000-0000-0000-000000000000";
    private final UUID aiidaId = UUID.fromString("00000000-0000-0000-0000-000000000000");
    @Spy
    @SuppressWarnings("unused")
    private final AiidaConfiguration config = new AiidaConfiguration("customerId",
                                                                     4,
                                                                     HANDSHAKE_URL,
                                                                     "tcp://localhost:1883",
                                                                     null);
    private final LogCaptor logCaptor = LogCaptor.forClass(AiidaPermissionService.class);
    @Mock
    private DataNeedsService mockDataNeedsService;
    @Mock
    private Outbox mockOutbox;
    @Mock
    private AiidaDataNeed mockDataNeed;
    @Mock
    private AiidaPermissionRequestViewRepository mockViewRepository;
    @Mock
    private MqttService mockMqttService;
    @Mock
    private AiidaPermissionRequest mockRequest;
    @Mock
    private MqttDto mockMqttDto;
    @Mock
    private DataNeedCalculationService calculationService;
    @Mock
    private ApplicationContext applicationContext;
    @Mock
    private JwtUtil jwtUtil;
    private AiidaPermissionService service;
    @Captor
    private ArgumentCaptor<PermissionEvent> permissionEventCaptor;

    public static Stream<Arguments> unsupportedDataNeedResults() {
        var timeframe = new Timeframe(LocalDate.now(ZoneOffset.UTC), LocalDate.now(ZoneOffset.UTC));
        return Stream.of(
                Arguments.of(new DataNeedNotSupportedResult("")),
                Arguments.of(new ValidatedHistoricalDataDataNeedResult(List.of(),
                                                                       timeframe,
                                                                       timeframe,
                                                                       new ValidatedHistoricalDataDataNeed(new RelativeDuration(
                                                                               null,
                                                                               null,
                                                                               null),
                                                                                                           EnergyType.ELECTRICITY,
                                                                                                           Granularity.PT5M,
                                                                                                           Granularity.P1Y))),
                Arguments.of(new AccountingPointDataNeedResult(timeframe, new AccountingPointDataNeed()))
        );
    }

    @BeforeEach
    void setUp() {
        service = new AiidaPermissionService(mockOutbox,
                                             mockDataNeedsService,
                                             mockMqttService,
                                             mockViewRepository,
                                             calculationService,
                                             Sinks.many().multicast().onBackpressureBuffer(),
                                             applicationContext,
                                             jwtUtil,
                                             "http://localhost:8080",
                                             new PlainCommonInformationModelConfiguration(
                                                     CodingSchemeTypeList.AUSTRIA_NATIONAL_CODING_SCHEME,
                                                     "fallbackId"
                                             ));
    }

    @AfterEach
    void tearDown() {
        logCaptor.clearLogs();
    }

    @Test
    void givenLimitDefaultsAndInboundMinMaxSchema_createValidateAndSendPermissionRequests_returnsAsExpected() throws Exception {
        // Given
        var start = LocalDate.now(ZoneOffset.UTC);
        var end = start.plusDays(24);
        when(calculationService.calculate(anyString())).thenReturn(
                new AiidaDataNeedResult(Set.of(AiidaSchema.MIN_MAX_ENVELOPE_CIM_V1_12),
                                        Set.of(AiidaSchema.MIN_MAX_ENVELOPE_CIM_V1_12),
                                        new Timeframe(start, end),
                                        inboundDataNeedWithSchemas(Set.of(AiidaSchema.MIN_MAX_ENVELOPE_CIM_V1_12))));
        when(jwtUtil.createJwt(eq("aiida"), anyString())).thenReturn("jwtToken");

        // When
        var dto = service.createValidateAndSendPermissionRequests(new PermissionRequestForCreation(connectionId,
                                                                                                   List.of(dataNeedId),
                                                                                                   meterId,
                                                                                                   BigDecimal.ONE,
                                                                                                   BigDecimal.TEN));

        // Then
        assertEquals(1, dto.permissionIds().size());
        verify(mockOutbox).commit(argThat(event -> event.status() == PermissionProcessStatus.VALIDATED));
    }

    @Test
    void givenLimitDefaultsButOutboundDataNeed_createValidateAndSendPermissionRequests_throws() {
        // Given
        var start = LocalDate.now(ZoneOffset.UTC);
        var end = start.plusDays(24);
        when(calculationService.calculate(anyString())).thenReturn(
                new AiidaDataNeedResult(Set.of(AiidaSchema.SMART_METER_P1_CIM_V1_04),
                                        Set.of(AiidaSchema.SMART_METER_P1_CIM_V1_04),
                                        new Timeframe(start, end),
                                        outboundDataNeedWithSchemas(Set.of(AiidaSchema.SMART_METER_P1_CIM_V1_04))));

        // When, Then
        assertThrows(DataNeedMalformedException.class,
                     () -> service.createValidateAndSendPermissionRequests(new PermissionRequestForCreation(connectionId,
                                                                                                            List.of(dataNeedId),
                                                                                                            meterId,
                                                                                                            BigDecimal.ONE,
                                                                                                            BigDecimal.TEN)));
        verify(mockOutbox).commit(argThat(event -> event.status() == MALFORMED));
    }

    @Test
    void givenActivePermissions_subscribesToActivePermissions() throws MqttException {
        // given
        var permission1 = mock(AiidaPermissionRequest.class);
        var permission2 = mock(AiidaPermissionRequest.class);
        when(permission1.permissionId()).thenReturn("perm-1");
        when(permission2.permissionId()).thenReturn("perm-2");
        when(mockViewRepository.findActivePermissionRequests()).thenReturn(List.of(permission1, permission2));

        // when
        service.subscribeToAllActivePermissionTopics();

        // then
        verify(mockViewRepository).findActivePermissionRequests();
        verify(mockMqttService).subscribeToOutboundDataTopic("perm-1");
        verify(mockMqttService).subscribeToStatusTopic("perm-1");
        verify(mockMqttService).subscribeToAcknowledgementTopic("perm-1");
        verify(mockMqttService).subscribeToOutboundDataTopic("perm-2");
        verify(mockMqttService).subscribeToStatusTopic("perm-2");
        verify(mockMqttService).subscribeToAcknowledgementTopic("perm-2");
    }

    @Test
    void givenNonExistingDataNeedId_createValidateAndSendPermissionRequests_throwsException() {
        // Given
        var nonExisting = "NonExisting";
        when(calculationService.calculate(anyString())).thenReturn(new DataNeedNotFoundResult());

        // Then
        assertThrows(DataNeedNotFoundException.class,
                // When
                     () -> service.createValidateAndSendPermissionRequests(new PermissionRequestForCreation("testConnId",
                                                                                                            List.of(nonExisting),
                                                                                                            meterId,
                                                                                                            null,
                                                                                                            null)));
    }

    @ParameterizedTest
    @MethodSource("unsupportedDataNeedResults")
    void givenUnsupportedDataNeed_createValidateAndSendPermissionRequests_throwsException(
            DataNeedCalculationResult calculationResult
    ) {
        // Given
        when(calculationService.calculate(anyString())).thenReturn(calculationResult);

        // When, Then
        assertThrows(UnsupportedDataNeedException.class,
                     () -> service.createValidateAndSendPermissionRequests(new PermissionRequestForCreation(connectionId,
                                                                                                            List.of(dataNeedId),
                                                                                                            meterId,
                                                                                                            null,
                                                                                                            null)));
    }

    @Test
    void givenValidInput_createValidateAndSendPermissionRequests_returnsAsExpected() throws Exception {
        // Given
        var start = LocalDate.now(ZoneOffset.UTC);
        var end = start.plusDays(24);
        when(calculationService.calculate(anyString())).thenReturn(
                new AiidaDataNeedResult(Set.of(AiidaSchema.SMART_METER_P1_CIM_V1_04,
                                               AiidaSchema.SMART_METER_P1_CIM_V1_12),
                                        Set.of(AiidaSchema.SMART_METER_P1_RAW,
                                               AiidaSchema.SMART_METER_P1_CIM_V1_04,
                                               AiidaSchema.SMART_METER_P1_CIM_V1_12),
                                        new Timeframe(start, end),
                                        new InboundAiidaDataNeed()));
        when(jwtUtil.createJwt(eq("aiida"), anyString())).thenReturn("jwtToken");

        // When
        var dto = service.createValidateAndSendPermissionRequests(new PermissionRequestForCreation(connectionId,
                                                                                                   List.of(dataNeedId),
                                                                                                   meterId,
                                                                                                   null,
                                                                                                   null));

        // Then
        assertAll(() -> assertDoesNotThrow(dto::permissionIds),
                  () -> assertEquals(1, dto.permissionIds().size()),
                  () -> assertEquals("jwtToken", dto.accessToken()),
                  () -> assertThat(dto.handshakeUrl()).endsWith(
                          "/region-connectors/aiida/permission-request/{permissionId}"),
                  () -> assertEquals(HANDSHAKE_URL, dto.handshakeUrl()));
    }

    @Test
    void givenInvalidInput_createValidateAndSendPermissionRequests_throws() {

        // Given
        var start = LocalDate.now(ZoneOffset.UTC);
        var end = start.plusDays(24);
        when(calculationService.calculate(anyString())).thenReturn(
                new AiidaDataNeedResult(Set.of(AiidaSchema.SMART_METER_P1_CIM_V1_04,
                                               AiidaSchema.SMART_METER_P1_CIM_V1_12),
                                        Set.of(AiidaSchema.SMART_METER_P1_RAW,
                                               AiidaSchema.SMART_METER_P1_CIM_V1_12),
                                        new Timeframe(start, end),
                                        new InboundAiidaDataNeed()));

        // When
        assertThrows(DataNeedMalformedException.class,
                     () -> service.createValidateAndSendPermissionRequests(new PermissionRequestForCreation(connectionId,
                                                                                                            List.of(dataNeedId),
                                                                                                            meterId,
                                                                                                            null,
                                                                                                            null)));
        verify(mockOutbox).commit(argThat(event -> event.status() == PermissionProcessStatus.CREATED));
        verify(mockOutbox).commit(argThat(event -> event.status() == MALFORMED));
    }

    @Test
    void givenLimitDefaultsButMissingMinMaxSchema_createValidateAndSendPermissionRequests_throws() {
        // Given
        var start = LocalDate.now(ZoneOffset.UTC);
        var end = start.plusDays(24);
        when(calculationService.calculate(anyString())).thenReturn(
                new AiidaDataNeedResult(Set.of(AiidaSchema.SMART_METER_P1_CIM_V1_04),
                                        Set.of(AiidaSchema.SMART_METER_P1_CIM_V1_04),
                                        new Timeframe(start, end),
                                        inboundDataNeedWithSchemas(Set.of(AiidaSchema.SMART_METER_P1_CIM_V1_04))));

        // When, Then
        assertThrows(DataNeedMalformedException.class,
                     () -> service.createValidateAndSendPermissionRequests(new PermissionRequestForCreation(connectionId,
                                                                                                            List.of(dataNeedId),
                                                                                                            meterId,
                                                                                                            BigDecimal.ONE,
                                                                                                            BigDecimal.TEN)));
        verify(mockOutbox).commit(argThat(event -> event.status() == MALFORMED));
    }

    @Test
    void givenValidInput_createValidateAndSendPermissionRequests_commitsThreeEvents() throws Exception {
        // Given
        var forCreation = new PermissionRequestForCreation(connectionId, List.of(dataNeedId), meterId, null, null);
        var start = LocalDate.now(ZoneOffset.UTC);
        var end = start.plusDays(24);
        when(calculationService.calculate(anyString())).thenReturn(
                new AiidaDataNeedResult(Set.of(AiidaSchema.SMART_METER_P1_CIM_V1_04),
                                        Set.of(AiidaSchema.SMART_METER_P1_CIM_V1_04),
                                        new Timeframe(start, end),
                                        new InboundAiidaDataNeed()));

        // When
        service.createValidateAndSendPermissionRequests(forCreation);

        // Then
        verify(mockOutbox).commit(argThat(event -> event.status() == PermissionProcessStatus.CREATED));
        verify(mockOutbox).commit(argThat(event -> event.status() == PermissionProcessStatus.VALIDATED));
        verify(mockOutbox).commit(argThat(event -> event.status() == PermissionProcessStatus.SENT_TO_PERMISSION_ADMINISTRATOR));
    }

    @Test
    void givenMultipleDataNeeds_createValidateAndSendPermissionRequests_returnsAsExpected() throws Exception {
        // Given
        var dataNeedId2 = "testDataNeedId2";
        var forCreation = new PermissionRequestForCreation(connectionId,
                                                           List.of(dataNeedId, dataNeedId2),
                                                           meterId,
                                                           null,
                                                           null);
        var start = LocalDate.now(ZoneOffset.UTC);
        var end = start.plusDays(24);
        when(calculationService.calculate(anyString())).thenReturn(
                new AiidaDataNeedResult(Set.of(AiidaSchema.SMART_METER_P1_CIM_V1_04),
                                        Set.of(AiidaSchema.SMART_METER_P1_CIM_V1_04),
                                        new Timeframe(start, end),
                                        new InboundAiidaDataNeed()));

        // When
        var dto = service.createValidateAndSendPermissionRequests(forCreation);

        // Then
        assertAll(() -> assertDoesNotThrow(dto::permissionIds),
                  () -> assertEquals(2, dto.permissionIds().size()),
                  () -> assertEquals(HANDSHAKE_URL, dto.handshakeUrl()));
    }

    @Test
    void givenNonExistingPermissionId_rejectPermission_throwsException() {
        // Given
        when(mockViewRepository.findById(permissionId)).thenReturn(Optional.empty());

        // When, Then
        assertThrows(PermissionNotFoundException.class, () -> service.rejectPermission(permissionId, aiidaId, REASON));
    }

    @Test
    void givenPermissionInInvalidState_rejectPermission_throwsException() {
        // Given
        when(mockViewRepository.findById(permissionId)).thenReturn(Optional.of(mockRequest));
        when(mockRequest.status()).thenReturn(PermissionProcessStatus.CREATED);

        // When, Then
        assertThrows(PermissionStateTransitionException.class, () -> service.rejectPermission(permissionId, aiidaId, REASON));
    }

    @Test
    void givenValidInput_rejectPermission_emitsRejectedStatusEvent() throws PermissionNotFoundException, PermissionStateTransitionException, NoSuchFieldException, IllegalAccessException {
        // Given
        when(mockViewRepository.findById(permissionId)).thenReturn(Optional.of(mockRequest));
        when(mockRequest.status()).thenReturn(PermissionProcessStatus.SENT_TO_PERMISSION_ADMINISTRATOR);

        // When
        service.rejectPermission(permissionId, aiidaId, REASON);

        // Then
        verify(mockOutbox, times(1)).commit(permissionEventCaptor.capture());
        var statusUpdateEvent = assertInstanceOf(AiidaStatusUpdateEvent.class,
                                                 permissionEventCaptor.getAllValues().getFirst());
        testAiidaIdReceivedEvent(statusUpdateEvent, REJECTED);
        assertEquals(REASON, statusUpdateEvent.message());

        var actualAiidaId = aiidaIdThroughReflection(statusUpdateEvent);
        assertEquals(aiidaId, actualAiidaId);
    }

    @Test
    void givenNonExistingPermissionId_unableToFulfillPermission_throwsException() {
        // Given
        when(mockViewRepository.findById(permissionId)).thenReturn(Optional.empty());

        // When, Then
        assertThrows(PermissionNotFoundException.class, () -> service.unableToFulfillPermission(permissionId, aiidaId, REASON));
    }

    @Test
    void givenPermissionInInvalidState_unableToFulfillPermission_throwsException() {
        // Given
        when(mockViewRepository.findById(permissionId)).thenReturn(Optional.of(mockRequest));
        when(mockRequest.status()).thenReturn(PermissionProcessStatus.CREATED);

        // When, Then
        assertThrows(PermissionStateTransitionException.class,
                     () -> service.unableToFulfillPermission(permissionId, aiidaId, REASON));
    }

    @Test
    void givenValidInput_unableToFulfillPermission_emitsUnfulfillableStatusEvent() throws PermissionNotFoundException, PermissionStateTransitionException, NoSuchFieldException, IllegalAccessException {
        // Given
        when(mockViewRepository.findById(permissionId)).thenReturn(Optional.of(mockRequest));
        when(mockRequest.status()).thenReturn(PermissionProcessStatus.SENT_TO_PERMISSION_ADMINISTRATOR);

        // When
        service.unableToFulfillPermission(permissionId, aiidaId, REASON);

        // Then
        verify(mockOutbox, times(1)).commit(permissionEventCaptor.capture());
        var statusUpdateEvent = assertInstanceOf(AiidaStatusUpdateEvent.class,
                                                 permissionEventCaptor.getAllValues().getFirst());
        testAiidaIdReceivedEvent(statusUpdateEvent, UNFULFILLABLE);
        assertEquals(REASON, statusUpdateEvent.message());

        var actualAiidaId = aiidaIdThroughReflection(statusUpdateEvent);
        assertEquals(aiidaId, actualAiidaId);
    }

    @Test
    void givenNonExistingPermissionId_revokePermission_throwsException() {
        // Given
        when(mockViewRepository.findById(permissionId)).thenReturn(Optional.empty());

        // When
        service.revokePermission(permissionId);

        // Then
        assertTrue(logCaptor.getErrorLogs().contains("Permission with permission id " + permissionId + " not found"));
    }

    @Test
    void givenPermissionInInvalidState_revokePermission_throwsException() {
        // Given
        when(mockViewRepository.findById(permissionId)).thenReturn(Optional.of(mockRequest));
        when(mockRequest.status()).thenReturn(PermissionProcessStatus.CREATED);

        // When
        service.revokePermission(permissionId);

        // Then
        assertTrue(logCaptor.getErrorLogs()
                            .contains("Permission with permission id " + permissionId + " could not be revoked"));
    }

    @Test
    void givenValidInput_revokePermission_deletesAclsAndEmitsRevokedStatusEvent() {
        // Given
        when(mockViewRepository.findById(permissionId)).thenReturn(Optional.of(mockRequest));
        when(mockRequest.status()).thenReturn(ACCEPTED);

        // When
        service.revokePermission(permissionId);

        // Then
        verify(mockMqttService).deleteAclsForPermission(permissionId);
        verify(mockOutbox).commit(argThat(event -> event.status() == PermissionProcessStatus.REVOKED && event.permissionId()
                                                                                                             .equals(permissionId)));
    }

    @Test
    void givenPermissionInInvalidState_externallyTerminatePermission_throwsException() {
        // Given
        when(mockViewRepository.findById(permissionId)).thenReturn(Optional.of(mockRequest));
        when(mockRequest.status()).thenReturn(TERMINATED);

        // When
        service.externallyTerminatePermission(permissionId);

        // Then
        verify(mockMqttService, never()).deleteAclsForPermission(permissionId);
        verify(mockOutbox, never()).commit(any());
    }

    @Test
    void givenValidInput_externallyTerminatePermission_deletesAclsAndEmitsTerminatedStatusEvent() {
        // Given
        when(mockViewRepository.findById(permissionId)).thenReturn(Optional.of(mockRequest));
        when(mockRequest.status()).thenReturn(REQUIRES_EXTERNAL_TERMINATION);

        // When
        service.externallyTerminatePermission(permissionId);

        // Then
        verify(mockMqttService).deleteAclsForPermission(permissionId);
        verify(mockOutbox).commit(argThat(event -> event.status() == EXTERNALLY_TERMINATED && event.permissionId()
                                                                                                   .equals(permissionId)));
    }

    static Stream<Arguments> externalStatusChanges() {
        return Stream.of(
                Arguments.of(StandardStatusTypeList.WITHDRAWN, ACCEPTED, REVOKED),
                Arguments.of(StandardStatusTypeList.DEACTIVATION, REQUIRES_EXTERNAL_TERMINATION, EXTERNALLY_TERMINATED),
                Arguments.of(StandardStatusTypeList.CONFIRMED, ACCEPTED, FULFILLED)
        );
    }

    @ParameterizedTest
    @MethodSource("externalStatusChanges")
    void givenPermissionMarketDocument_statusChangedExternally_appliesStatus(
            StandardStatusTypeList cimStatus,
            PermissionProcessStatus currentStatus,
            PermissionProcessStatus expectedStatus
    ) {
        // Given
        when(mockViewRepository.findById(permissionId)).thenReturn(Optional.of(mockRequest));
        when(mockRequest.status()).thenReturn(currentStatus);

        // When
        service.statusChangedExternally(permissionMarketDocument(cimStatus.value()));

        // Then
        verify(mockMqttService).deleteAclsForPermission(permissionId);
        verify(mockOutbox).commit(argThat(event -> event.status() == expectedStatus && event.permissionId()
                                                                                            .equals(permissionId)));
    }

    @Test
    void givenUnsupportedStatus_statusChangedExternally_doesNothing() {
        // When
        service.statusChangedExternally(permissionMarketDocument(StandardStatusTypeList.REJECTED.value()));

        // Then
        verifyNoInteractions(mockMqttService);
        verifyNoInteractions(mockOutbox);
    }

    @Test
    void givenUnknownStatusCode_statusChangedExternally_doesNotThrow() {
        // When, Then
        assertDoesNotThrow(() -> service.statusChangedExternally(permissionMarketDocument("unknown")));
        verifyNoInteractions(mockOutbox);
    }

    @Test
    void givenPermissionInInvalidState_fulfillPermission_throwsException() {
        // Given
        when(mockViewRepository.findById(permissionId)).thenReturn(Optional.of(mockRequest));
        when(mockRequest.status()).thenReturn(PermissionProcessStatus.CREATED);

        // When
        service.fulfillPermission(permissionId);

        // Then
        verify(mockMqttService, never()).deleteAclsForPermission(permissionId);
        verify(mockOutbox, never()).commit(any());
    }

    @Test
    void givenValidInput_fulfillPermission_deletesAclsAndEmitsFulfilledStatusEvent() {
        // Given
        when(mockViewRepository.findById(permissionId)).thenReturn(Optional.of(mockRequest));
        when(mockRequest.status()).thenReturn(ACCEPTED);

        // When
        service.fulfillPermission(permissionId);

        // Then
        verify(mockMqttService).deleteAclsForPermission(permissionId);
        verify(mockOutbox).commit(argThat(event -> event.status() == FULFILLED && event.permissionId()
                                                                                       .equals(permissionId)));
    }

    @Test
    void givenNonExistingPermissionId_acceptPermission_throwsException() {
        // Given
        when(mockViewRepository.findById(permissionId)).thenReturn(Optional.empty());

        // When, Then
        assertThrows(PermissionNotFoundException.class, () -> service.acceptPermission(permissionId, aiidaId));
    }

    @Test
    void givenPermissionInInvalidState_acceptPermission_throwsException() {
        // Given
        when(mockViewRepository.findById(permissionId)).thenReturn(Optional.of(mockRequest));
        when(mockRequest.status()).thenReturn(PermissionProcessStatus.CREATED);

        // When, Then
        assertThrows(PermissionStateTransitionException.class, () -> service.acceptPermission(permissionId, aiidaId));
    }

    @Test
    void givenValidInput_acceptPermission_subscribeToStatusTopic_throwsException() throws CredentialsAlreadyExistException, PermissionNotFoundException, PermissionStateTransitionException, MqttException, DataNeedNotFoundException {
        // Given
        when(mockViewRepository.findById(permissionId)).thenReturn(Optional.of(mockRequest));
        when(mockViewRepository.findByPermissionId(permissionId)).thenReturn(Optional.of(mockRequest));
        when(mockRequest.dataNeedId()).thenReturn(dataNeedId);
        when(mockDataNeedsService.findById(dataNeedId)).thenReturn(Optional.of(mockDataNeed));
        when(mockRequest.status()).thenReturn(PermissionProcessStatus.SENT_TO_PERMISSION_ADMINISTRATOR);
        when(mockMqttService.createCredentialsAndAclForPermission(permissionId, false, false)).thenReturn(mockMqttDto);
        doThrow(MqttException.class).when(mockMqttService).subscribeToStatusTopic(permissionId);

        // When
        service.acceptPermission(permissionId, aiidaId);

        // Then
        assertTrue(logCaptor.getErrorLogs()
                            .contains("Something went wrong when subscribing to a topic for permission " + permissionId));
    }

    @Test
    void givenValidInput_acceptPermission_createsCredentials_andEmitsAcceptedAndCreatedCredentialsEvent() throws PermissionNotFoundException, PermissionStateTransitionException, CredentialsAlreadyExistException, MqttException, NoSuchFieldException, IllegalAccessException, DataNeedNotFoundException {
        // Given
        when(mockViewRepository.findById(permissionId)).thenReturn(Optional.of(mockRequest));
        when(mockViewRepository.findByPermissionId(permissionId)).thenReturn(Optional.of(mockRequest));
        when(mockRequest.dataNeedId()).thenReturn(dataNeedId);
        when(mockDataNeedsService.findById(dataNeedId)).thenReturn(Optional.of(mockDataNeed));
        when(mockRequest.status()).thenReturn(PermissionProcessStatus.SENT_TO_PERMISSION_ADMINISTRATOR);
        when(mockMqttService.createCredentialsAndAclForPermission(permissionId, false, false)).thenReturn(mockMqttDto);

        // When
        service.acceptPermission(permissionId, aiidaId);

        // Then
        verify(mockOutbox, times(2)).commit(permissionEventCaptor.capture());
        assertEquals(2, permissionEventCaptor.getAllValues().size());
        assertEquals(ACCEPTED, permissionEventCaptor.getAllValues().getFirst().status());
        assertEquals(permissionId, permissionEventCaptor.getAllValues().getFirst().permissionId());

        var aiidaIdReceivedEvent = (AiidaIdReceivedEvent) permissionEventCaptor.getAllValues().getFirst();
        testAiidaIdReceivedEvent(aiidaIdReceivedEvent, ACCEPTED);

        var actualAiidaId = aiidaIdThroughReflection(aiidaIdReceivedEvent);
        assertEquals(aiidaId, actualAiidaId);


        assertInstanceOf(MqttCredentialsCreatedEvent.class, permissionEventCaptor.getAllValues().get(1));
        assertEquals(ACCEPTED, permissionEventCaptor.getAllValues().get(1).status());
        assertEquals(permissionId, permissionEventCaptor.getAllValues().get(1).permissionId());

        verify(mockMqttService).subscribeToOutboundDataTopic(permissionId);
        verify(mockMqttService).subscribeToStatusTopic(permissionId);
        verify(mockMqttService).subscribeToAcknowledgementTopic(permissionId);
    }

    @Test
    void givenPermissionInInvalidState_terminatePermission_emitsFailedToTerminateEvent() {
        // Given
        var expectedMessage = "Cannot transition permission '%s' to state '%s', as it is not in a one of the permitted states '%s' but in state '%s'".formatted(
                permissionId,
                PermissionProcessStatus.TERMINATED.name(),
                List.of(ACCEPTED),
                PermissionProcessStatus.FULFILLED);
        when(mockViewRepository.findById(permissionId)).thenReturn(Optional.of(mockRequest));
        when(mockRequest.status()).thenReturn(PermissionProcessStatus.FULFILLED);

        // When
        service.terminatePermission(permissionId);

        // Then
        verify(mockOutbox).commit(argThat(event -> event.status() == PermissionProcessStatus.FAILED_TO_TERMINATE
                                                   && event instanceof FailedToTerminateEvent failedEvent
                                                   && expectedMessage.equals(failedEvent.message())));
    }

    @Test
    void givenExceptionDuringTerminate_terminatePermission_emitsFailedToTerminateEvent() throws MqttException {
        // Given
        doThrow(new MqttException(1234567)).when(mockMqttService).publishPermissionCommand(any());
        when(mockViewRepository.findById(permissionId)).thenReturn(Optional.of(mockRequest));
        when(mockRequest.status()).thenReturn(ACCEPTED);

        // When
        service.terminatePermission(permissionId);

        // Then
        verify(mockOutbox).commit(argThat(event -> event.status() == PermissionProcessStatus.FAILED_TO_TERMINATE
                                                   && event instanceof FailedToTerminateEvent failedEvent
                                                   && Objects.requireNonNull(failedEvent.message()).contains("1234567")));
    }

    @Test
    void givenSuccessfulSend_terminatePermission_emitsTerminatedEvents() {
        // Given
        when(mockViewRepository.findById(permissionId)).thenReturn(Optional.of(mockRequest));
        when(mockRequest.status()).thenReturn(ACCEPTED);

        // When
        service.terminatePermission(permissionId);

        // Then
        verify(mockOutbox).commit(argThat(event -> event.status() == PermissionProcessStatus.TERMINATED));
        verify(mockOutbox).commit(argThat(event -> event.status() == REQUIRES_EXTERNAL_TERMINATION));
    }

    @Test
    void givenNonExistingPermissionId_detailsForPermission_throws() {
        // Given
        when(mockViewRepository.findByPermissionId(anyString())).thenReturn(Optional.empty());

        // When, Then
        assertThrows(PermissionNotFoundException.class, () -> service.detailsForPermission("nonExistingPermissionId"));
    }

    @Test
    void givenValidPermissionId_detailsForPermission_returnsAsExpected() throws DataNeedNotFoundException, PermissionNotFoundException {
        // Given
        when(mockViewRepository.findByPermissionId(permissionId)).thenReturn(Optional.of(mockRequest));
        when(mockRequest.permissionId()).thenReturn(permissionId);
        when(mockRequest.dataNeedId()).thenReturn("dataNeedId");
        when(mockDataNeedsService.findById("dataNeedId")).thenReturn(Optional.of(mockDataNeed));
        when(mockDataNeed.name()).thenReturn("MyName");

        // When
        var details = service.detailsForPermission(permissionId);

        // Then
        assertEquals(permissionId, details.request().permissionId());
        assertEquals("dataNeedId", details.request().dataNeedId());
        assertEquals("MyName", details.dataNeed().name());
        assertEquals("NAT", details.codingScheme());
    }

    private InboundAiidaDataNeed inboundDataNeedWithSchemas(Set<AiidaSchema> schemas) {
        var dataNeed = new InboundAiidaDataNeed();
        setField(dataNeed, "type", InboundAiidaDataNeed.DISCRIMINATOR_VALUE);
        setField(dataNeed, "schemas", schemas);
        return dataNeed;
    }

    private OutboundAiidaDataNeed outboundDataNeedWithSchemas(Set<AiidaSchema> schemas) {
        var dataNeed = new OutboundAiidaDataNeed();
        setField(dataNeed, "type", OutboundAiidaDataNeed.DISCRIMINATOR_VALUE);
        setField(dataNeed, "schemas", schemas);
        return dataNeed;
    }

    private void testAiidaIdReceivedEvent(AiidaIdReceivedEvent aiidaIdReceivedEvent, PermissionProcessStatus status) {
        assertInstanceOf(AiidaIdReceivedEvent.class, aiidaIdReceivedEvent);
        assertEquals(status, aiidaIdReceivedEvent.status());
        assertEquals(permissionId, aiidaIdReceivedEvent.permissionId());
    }

    private UUID aiidaIdThroughReflection(AiidaIdReceivedEvent aiidaIdReceivedEvent) throws NoSuchFieldException, IllegalAccessException {
        var aiidaIdField = AiidaIdReceivedEvent.class.getDeclaredField("aiidaId");
        aiidaIdField.setAccessible(true);

        return (UUID) aiidaIdField.get(aiidaIdReceivedEvent);
    }

    private RequestPermissionEnvelope permissionMarketDocument(String status) {
        return new RequestPermissionEnvelope()
                .withMessageDocumentHeader(new MessageDocumentHeader()
                                                   .withMetaInformation(new MetaInformation()
                                                                                .withRequestPermissionId(permissionId)))
                .withMarketDocument(new RequestPermissionMarketDocument()
                                            .withRequestPermission(new RequestPermission()
                                                                           .withMktActivityRecords(new MktActivityRecord()
                                                                                                           .withStatus(status))));
    }
}
