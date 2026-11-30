// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.regionconnector.aiida.mqtt.message.processor.acknowledgement;

import energy.eddie.api.agnostic.aiida.SemanticAcknowledgementDto;
import energy.eddie.api.agnostic.aiida.SemanticAcknowledgementStatus;
import energy.eddie.cim.agnostic.PermissionProcessStatus;
import energy.eddie.regionconnector.aiida.permission.request.AiidaPermissionRequest;
import energy.eddie.regionconnector.aiida.permission.request.persistence.AiidaPermissionRequestViewRepository;
import org.eclipse.paho.mqttv5.common.MqttMessage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Sinks;
import reactor.test.StepVerifier;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SemanticAcknowledgementMessageProcessorTest {
    private static final UUID PERMISSION_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

    @Mock
    private AiidaPermissionRequestViewRepository permissionRepository;
    @Mock
    private ObjectMapper objectMapper;
    @Mock
    private AiidaPermissionRequest permission;

    @Test
    void processMessage_withValidPermission_emitsSemanticAcknowledgement() {
        var acknowledgement = new SemanticAcknowledgementDto(
                PERMISSION_ID,
                "document-1",
                2,
                SemanticAcknowledgementStatus.ACCEPTED,
                null
        );
        Sinks.Many<SemanticAcknowledgementDto> sink = Sinks.many().unicast().onBackpressureBuffer();
        var processor = new SemanticAcknowledgementMessageProcessor(permissionRepository, objectMapper, sink);
        when(objectMapper.readValue(any(byte[].class), eq(SemanticAcknowledgementDto.class)))
                .thenReturn(acknowledgement);
        when(permissionRepository.findByPermissionId(PERMISSION_ID.toString())).thenReturn(Optional.of(permission));
        when(permission.status()).thenReturn(PermissionProcessStatus.ACCEPTED);
        when(permission.start()).thenReturn(LocalDate.now(ZoneId.systemDefault()).minusDays(1));
        when(permission.end()).thenReturn(LocalDate.now(ZoneId.systemDefault()).plusDays(1));

        StepVerifier.create(sink.asFlux())
                    .then(() -> assertDoesNotThrow(() -> processor.processMessage(new MqttMessage())))
                    .expectNext(acknowledgement)
                    .thenCancel()
                    .verify();

        assertThat(processor.forTopicPath()).isEqualTo("acknowledgement/semantic-acknowledgement");
    }
}
