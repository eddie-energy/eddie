// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.regionconnector.aiida.mqtt.message.processor.acknowledgement;

import energy.eddie.api.agnostic.aiida.SemanticAcknowledgementDto;
import energy.eddie.regionconnector.aiida.exceptions.PermissionInvalidException;
import energy.eddie.regionconnector.aiida.mqtt.message.processor.BaseMessageProcessor;
import energy.eddie.regionconnector.aiida.mqtt.topic.MqttTopicType;
import energy.eddie.regionconnector.aiida.permission.request.persistence.AiidaPermissionRequestViewRepository;
import energy.eddie.regionconnector.shared.exceptions.PermissionNotFoundException;
import org.eclipse.paho.mqttv5.common.MqttMessage;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Sinks;
import tools.jackson.databind.ObjectMapper;

@Component
public class SemanticAcknowledgementMessageProcessor extends BaseMessageProcessor {
    private final Sinks.Many<SemanticAcknowledgementDto> sink;

    public SemanticAcknowledgementMessageProcessor(
            AiidaPermissionRequestViewRepository permissionRequestViewRepository,
            ObjectMapper objectMapper,
            Sinks.Many<SemanticAcknowledgementDto> sink
    ) {
        super(permissionRequestViewRepository, objectMapper);
        this.sink = sink;
    }

    @Override
    public void processMessage(MqttMessage message) throws PermissionNotFoundException, PermissionInvalidException {
        var acknowledgement = objectMapper.readValue(message.getPayload(), SemanticAcknowledgementDto.class);
        getAndValidatePermissionRequest(acknowledgement.permissionId().toString());
        logger.debug("Received semantic acknowledgement for permission {} and document {}",
                     acknowledgement.permissionId(),
                     acknowledgement.documentId());
        sink.tryEmitNext(acknowledgement);
    }

    @Override
    public String forTopicPath() {
        return String.join("/",
                           MqttTopicType.ACKNOWLEDGEMENT.baseTopicName(),
                           SemanticAcknowledgementDto.TOPIC_SUFFIX);
    }
}
