// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.aiida.services;

import energy.eddie.aiida.errors.acknowledgement.InvalidSemanticAcknowledgementException;
import energy.eddie.aiida.models.datasource.mqtt.inbound.InboundDataSource;
import energy.eddie.aiida.models.datasource.mqtt.inbound.InboundProvisioningType;
import energy.eddie.aiida.models.permission.InboundPermission;
import energy.eddie.aiida.models.permission.dataneed.InboundAiidaLocalDataNeed;
import energy.eddie.aiida.repositories.PermissionRepository;
import energy.eddie.aiida.services.inbound.AcknowledgementPublisher;
import energy.eddie.aiida.services.secrets.SecretsService;
import energy.eddie.api.agnostic.aiida.SemanticAcknowledgementDto;
import energy.eddie.api.agnostic.aiida.SemanticAcknowledgementStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SemanticAcknowledgementServiceTest {
    private static final UUID PERMISSION_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final String ACCESS_CODE = "access-code";
    @Mock
    private PermissionRepository permissionRepository;
    @Mock
    private SecretsService secretsService;
    @Mock
    private AcknowledgementPublisher acknowledgementPublisher;
    @Mock
    private InboundPermission permission;
    @Mock
    private InboundAiidaLocalDataNeed dataNeed;
    @Mock
    private InboundDataSource dataSource;

    private SemanticAcknowledgementService service;

    @BeforeEach
    void setUp() {
        service = new SemanticAcknowledgementService(
                permissionRepository,
                secretsService,
                acknowledgementPublisher
        );
    }

    @Test
    void acknowledgeFromRest_withAcceptedResult_forwardsToEddie() throws Exception {
        arrangePermission(true, InboundProvisioningType.REST_BEARER);
        when(dataSource.accessCode()).thenReturn("secret-alias");
        when(secretsService.loadSecret("secret-alias")).thenReturn(ACCESS_CODE);
        var dto = acknowledgement(SemanticAcknowledgementStatus.ACCEPTED);

        service.acknowledgeFromRest(PERMISSION_ID, ACCESS_CODE, InboundProvisioningType.REST_BEARER, dto);

        verify(acknowledgementPublisher).publishSemanticAcknowledgement(dataSource, dto);
    }

    @Test
    void acknowledgeFromMqtt_whenAcknowledgementsAreNotRequested_rejectsResult() {
        arrangePermission(false, InboundProvisioningType.MQTT_SERVER);

        assertThrows(
                InvalidSemanticAcknowledgementException.class,
                () -> service.acknowledgeFromMqtt(PERMISSION_ID,
                                                  acknowledgement(SemanticAcknowledgementStatus.ACCEPTED))
        );

        verifyNoInteractions(acknowledgementPublisher);
    }

    @Test
    void acknowledgeFromMqtt_withRejectedResult_forwardsToEddie() throws Exception {
        arrangePermission(true, InboundProvisioningType.MQTT_CLIENT);
        var acknowledgement = acknowledgement(SemanticAcknowledgementStatus.REJECTED);

        service.acknowledgeFromMqtt(PERMISSION_ID, acknowledgement);

        verify(acknowledgementPublisher).publishSemanticAcknowledgement(dataSource, acknowledgement);
    }

    @Test
    void acknowledgeFromMqtt_withMismatchedPermissionId_rejectsResult() {
        arrangePermissionForValidation(InboundProvisioningType.MQTT_SERVER);
        var acknowledgement = new SemanticAcknowledgementDto(
                UUID.fromString("00000000-0000-0000-0000-000000000099"),
                "document-1",
                2,
                SemanticAcknowledgementStatus.ACCEPTED,
                null
        );

        assertThrows(
                InvalidSemanticAcknowledgementException.class,
                () -> service.acknowledgeFromMqtt(PERMISSION_ID, acknowledgement)
        );

        verifyNoInteractions(acknowledgementPublisher);
    }

    @Test
    void acknowledgeFromMqtt_withoutConnectionLimitSupport_rejectsResult() {
        arrangePermissionForValidation(InboundProvisioningType.MQTT_SERVER);
        when(permission.supportsConnectionLimits()).thenReturn(false);

        assertThrows(
                InvalidSemanticAcknowledgementException.class,
                () -> service.acknowledgeFromMqtt(PERMISSION_ID,
                                                  acknowledgement(SemanticAcknowledgementStatus.ACCEPTED))
        );

        verifyNoInteractions(acknowledgementPublisher);
    }

    @Test
    void acknowledgeFromMqtt_withNoProvisioning_ignoresAcknowledgement() throws Exception {
        arrangePermission(true, InboundProvisioningType.NONE);

        service.acknowledgeFromMqtt(PERMISSION_ID, acknowledgement(SemanticAcknowledgementStatus.ACCEPTED));

        verifyNoInteractions(acknowledgementPublisher);
        verify(permission, never()).supportsConnectionLimits();
    }

    @Test
    void acknowledgeFromRest_withNoProvisioning_ignoresAcknowledgement() throws Exception {
        arrangePermission(true, InboundProvisioningType.NONE);

        service.acknowledgeFromRest(
                PERMISSION_ID,
                ACCESS_CODE,
                InboundProvisioningType.REST_BEARER,
                acknowledgement(SemanticAcknowledgementStatus.ACCEPTED)
        );

        verifyNoInteractions(secretsService, acknowledgementPublisher);
        verify(permission, never()).supportsConnectionLimits();
    }

    private void arrangePermission(boolean acknowledgementRequired, InboundProvisioningType provisioningType) {
        when(permissionRepository.findById(PERMISSION_ID)).thenReturn(Optional.of(permission));
        when(permission.dataSource()).thenReturn(dataSource);
        when(dataSource.inboundProvisioningType()).thenReturn(provisioningType);
        if (provisioningType != InboundProvisioningType.NONE) {
            when(permission.id()).thenReturn(PERMISSION_ID);
            when(permission.supportsConnectionLimits()).thenReturn(true);
            when(permission.dataNeed()).thenReturn(dataNeed);
            when(dataNeed.acknowledgementRequired()).thenReturn(acknowledgementRequired);
        }
    }

    private void arrangePermissionForValidation(InboundProvisioningType provisioningType) {
        when(permissionRepository.findById(PERMISSION_ID)).thenReturn(Optional.of(permission));
        when(permission.dataSource()).thenReturn(dataSource);
        when(dataSource.inboundProvisioningType()).thenReturn(provisioningType);
        when(permission.id()).thenReturn(PERMISSION_ID);
    }

    private SemanticAcknowledgementDto acknowledgement(SemanticAcknowledgementStatus status) {
        return new SemanticAcknowledgementDto(PERMISSION_ID, "document-1", 2, status, null);
    }
}
