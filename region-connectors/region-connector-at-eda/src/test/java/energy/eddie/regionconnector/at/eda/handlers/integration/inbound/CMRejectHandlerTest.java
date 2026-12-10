// SPDX-FileCopyrightText: 2024-2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.regionconnector.at.eda.handlers.integration.inbound;

import energy.eddie.api.agnostic.Granularity;
import energy.eddie.api.agnostic.data.needs.DataNeedCalculationService;
import energy.eddie.api.agnostic.data.needs.EnergyDirection;
import energy.eddie.api.agnostic.data.needs.Timeframe;
import energy.eddie.api.agnostic.data.needs.ValidatedHistoricalDataDataNeedResult;
import energy.eddie.cim.agnostic.PermissionProcessStatus;
import energy.eddie.dataneeds.needs.ValidatedHistoricalDataDataNeed;
import energy.eddie.regionconnector.at.api.AtPermissionRequestProjection;
import energy.eddie.regionconnector.at.api.AtPermissionRequestRepository;
import energy.eddie.regionconnector.at.eda.config.AtConfiguration;
import energy.eddie.regionconnector.at.eda.dto.SimpleResponseData;
import energy.eddie.regionconnector.at.eda.models.CMRequestStatus;
import energy.eddie.regionconnector.at.eda.models.ConsentData;
import energy.eddie.regionconnector.at.eda.models.ResponseCode;
import energy.eddie.regionconnector.at.eda.permission.request.events.EdaAnswerEvent;
import energy.eddie.regionconnector.at.eda.permission.request.events.ValidatedEvent;
import energy.eddie.regionconnector.at.eda.permission.request.events.ValidatedEventFactory;
import energy.eddie.regionconnector.at.eda.ponton.messenger.NotificationMessageType;
import energy.eddie.regionconnector.at.eda.requests.EdaGroupingIdFactory;
import energy.eddie.regionconnector.at.eda.requests.restricted.enums.AllowedGranularity;
import energy.eddie.regionconnector.shared.event.sourcing.Outbox;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CMRejectHandlerTest {
    @InjectMocks
    CMRejectHandler handler;
    @Mock
    private DataNeedCalculationService dataNeedCalculationService;
    @Spy
    @SuppressWarnings("unused") // injected
    private ValidatedEventFactory validatedEventFactory = new ValidatedEventFactory(
            new EdaGroupingIdFactory(new AtConfiguration("test", null, ""))
    );
    @Mock
    private Outbox outbox;

    @Mock
    private AtPermissionRequestRepository repository;

    @Captor
    private ArgumentCaptor<ValidatedEvent> validatedEventCaptor;
    @Captor
    private ArgumentCaptor<EdaAnswerEvent> edaAnswerEventCaptor;

    @SuppressWarnings("DataFlowIssue")
    @Test
    void testCmRequestStatusMessage_retriesOnConsentRequestIdAlreadyExists() {
        // Given
        var permissionRequest = projection(AllowedGranularity.PT15M);

        when(repository.findByConversationIdOrCMRequestId(any(), any()))
                .thenReturn(List.of(permissionRequest));
        CMRequestStatus cmRequestStatus = cmRequestStatus(ResponseCode.KnownResponseCodes.CONSENT_REQUEST_ID_ALREADY_EXISTS);

        // When
        handler.handleCMReject(cmRequestStatus);

        // Then
        verify(outbox).commit(validatedEventCaptor.capture());
        assertAll(
                () -> assertEquals(permissionRequest.getPermissionStart(), validatedEventCaptor.getValue().start()),
                () -> assertEquals(permissionRequest.getPermissionEnd(), validatedEventCaptor.getValue().end()),
                () -> assertEquals(permissionRequest.getGranularity(),
                                   validatedEventCaptor.getValue().granularity().name())
        );
    }

    @Test
    void testCmRequestStatusMessage_retriesWithHigherGranularity() {
        // Given
        var permissionRequest = projection(AllowedGranularity.PT15M);
        when(repository.findByConversationIdOrCMRequestId(any(), any()))
                .thenReturn(List.of(permissionRequest));
        var cmRequestStatus = cmRequestStatus(ResponseCode.KnownResponseCodes.REQUESTED_DATA_NOT_DELIVERABLE);
        var now = LocalDate.now(ZoneOffset.UTC);
        var timeframe = new Timeframe(now, now);
        when(dataNeedCalculationService.calculate(eq("dnid"), any()))
                .thenReturn(new ValidatedHistoricalDataDataNeedResult(List.of(Granularity.PT15M, Granularity.P1D),
                                                                      timeframe,
                                                                      timeframe,
                                                                      new ValidatedHistoricalDataDataNeed()));

        // When
        handler.handleCMReject(cmRequestStatus);

        // Then
        verify(outbox).commit(validatedEventCaptor.capture());
        assertEquals(AllowedGranularity.P1D, validatedEventCaptor.getValue().granularity());
    }

    @Test
    void testCmRequestStatusMessage_doesNotRetryOnUnsupportedGranularity() {
        // Given
        var permissionRequest = projection(AllowedGranularity.PT15M);
        when(repository.findByConversationIdOrCMRequestId(any(), any()))
                .thenReturn(List.of(permissionRequest));
        CMRequestStatus cmRequestStatus = cmRequestStatus(ResponseCode.KnownResponseCodes.REQUESTED_DATA_NOT_DELIVERABLE);
        var now = LocalDate.now(ZoneOffset.UTC);
        var timeframe = new Timeframe(now, now);
        when(dataNeedCalculationService.calculate(eq("dnid"), any()))
                .thenReturn(new ValidatedHistoricalDataDataNeedResult(List.of(Granularity.PT15M),
                                                                      timeframe,
                                                                      timeframe,
                                                                      new ValidatedHistoricalDataDataNeed()));

        // When
        handler.handleCMReject(cmRequestStatus);

        // Then
        verify(outbox).commit(edaAnswerEventCaptor.capture());
        assertEquals(PermissionProcessStatus.INVALID, edaAnswerEventCaptor.getValue().status());
    }

    @Test
    void testCmRequestStatusMessage_doesNotRetryOnHighestGranularity() {
        // Given
        var permissionRequest = projection(AllowedGranularity.P1D);
        when(repository.findByConversationIdOrCMRequestId(any(), any()))
                .thenReturn(List.of(permissionRequest));
        CMRequestStatus cmRequestStatus = cmRequestStatus(ResponseCode.KnownResponseCodes.REQUESTED_DATA_NOT_DELIVERABLE);

        // When
        handler.handleCMReject(cmRequestStatus);

        // Then
        verify(outbox).commit(edaAnswerEventCaptor.capture());
        assertEquals(PermissionProcessStatus.INVALID, edaAnswerEventCaptor.getValue().status());
    }

    @Test
    void testCmRequestStatusMessage_receivingTimeOutEmitsTimeOut() {
        // Given
        var permissionRequest = projection(AllowedGranularity.P1D);
        when(repository.findByConversationIdOrCMRequestId(any(), any()))
                .thenReturn(List.of(permissionRequest));
        CMRequestStatus cmRequestStatus = cmRequestStatus(ResponseCode.KnownResponseCodes.TIMEOUT);

        // When
        handler.handleCMReject(cmRequestStatus);

        // Then
        verify(outbox).commit(edaAnswerEventCaptor.capture());
        assertEquals(PermissionProcessStatus.TIMED_OUT, edaAnswerEventCaptor.getValue().status());
    }

    @Test
    void testCmRequestStatusMessage_receivingRejectedEmitsRejected() {
        // Given
        var permissionRequest = projection(AllowedGranularity.P1D);
        when(repository.findByConversationIdOrCMRequestId(any(), any()))
                .thenReturn(List.of(permissionRequest));
        CMRequestStatus cmRequestStatus = cmRequestStatus(ResponseCode.KnownResponseCodes.REJECTED);

        // When
        handler.handleCMReject(cmRequestStatus);

        // Then
        verify(outbox).commit(edaAnswerEventCaptor.capture());
        assertEquals(PermissionProcessStatus.REJECTED, edaAnswerEventCaptor.getValue().status());
    }

    private static AtPermissionRequestProjection projection(AllowedGranularity allowedGranularity) {
        return new AtPermissionRequestProjectionTest(
                "pid",
                "connectionId",
                "cmRequestId",
                "conversationId",
                LocalDate.now(ZoneId.systemDefault()),
                LocalDate.now(ZoneId.systemDefault()),
                "dnid",
                "dsoId",
                "meteringPointId",
                "consentId",
                "message",
                allowedGranularity.name(),
                PermissionProcessStatus.SENT_TO_PERMISSION_ADMINISTRATOR.name(),
                Instant.now(),
                EnergyDirection.CONSUMPTION, 100);
    }

    private static CMRequestStatus cmRequestStatus(ResponseCode.KnownResponseCodes responseCode) {
        return new CMRequestStatus(
                NotificationMessageType.CCMO_REJECT,
                "conversationId",
                null,
                List.of(ConsentData.fromResponseData(
                        new SimpleResponseData("", "", List.of(responseCode.getCode())
                        )))
        );
    }
}
