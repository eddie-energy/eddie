// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.aiida.adapters.datasource.inbound.ack.opaque;

import energy.eddie.aiida.adapters.datasource.inbound.ack.BaseAckFormatterStrategy;
import energy.eddie.aiida.config.CimConfiguration;
import energy.eddie.aiida.models.datasource.mqtt.inbound.InboundDataSource;
import energy.eddie.aiida.models.record.InboundProcessingResult;
import energy.eddie.aiida.models.record.InboundRecord;
import energy.eddie.aiida.services.ApplicationInformationService;
import energy.eddie.api.agnostic.aiida.AiidaSchema;
import energy.eddie.cim.agnostic.OpaqueEnvelope;
import energy.eddie.cim.v1_12.StandardDocumentTypeList;
import energy.eddie.cim.v1_12.StandardRoleTypeList;
import energy.eddie.cim.v1_12.ack.AcknowledgementEnvelope;
import energy.eddie.cim.v1_12.ack.AcknowledgementMarketDocument;
import energy.eddie.cim.v1_12.ack.MessageDocumentHeader;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.time.ZonedDateTime;
import java.util.UUID;

@Component
public class OpaqueAckFormatterStrategy extends BaseAckFormatterStrategy {
    public OpaqueAckFormatterStrategy(
            ApplicationInformationService applicationInformationService,
            CimConfiguration cimConfiguration,
            ObjectMapper objectMapper
    ) {
        super(applicationInformationService, cimConfiguration, objectMapper);
    }

    @Override
    public AiidaSchema supportedSchema() {
        return AiidaSchema.OPAQUE;
    }

    @Override
    public AcknowledgementEnvelope convert(
            InboundRecord inboundRecord,
            InboundProcessingResult processingResult
    ) {
        var opaqueEnvelope = objectMapper.readValue(inboundRecord.payload(), OpaqueEnvelope.class);
        var now = ZonedDateTime.now(UTC);

        var header = new MessageDocumentHeader()
                .withCreationDateTime(now)
                .withMetaInformation(toMetaInformation(inboundRecord.dataSource(), opaqueEnvelope.connectionId()));

        return new AcknowledgementEnvelope()
                .withMessageDocumentHeader(header)
                .withMarketDocument(toMarketDocument(now, opaqueEnvelope, inboundRecord.dataSource(), processingResult));
    }

    private AcknowledgementMarketDocument toMarketDocument(
            ZonedDateTime now,
            OpaqueEnvelope opaqueEnvelope,
            InboundDataSource dataSource,
            InboundProcessingResult processingResult
    ) {
        return new AcknowledgementMarketDocument()
                .withMRID(UUID.randomUUID().toString())
                .withCreatedDateTime(now)
                .withSenderMarketParticipantMRID(aiidaPartyId())
                .withSenderMarketParticipantMarketRoleType(StandardRoleTypeList.CONSUMER.value())
                .withReceiverMarketParticipantMRID(eddiePartyId(dataSource))
                .withReceivedMarketDocumentCreatedDateTime(opaqueEnvelope.timestamp())
                .withReceivedMarketDocumentMRID(opaqueEnvelope.messageId())
                .withReceivedMarketDocumentType(StandardDocumentTypeList.ACKNOWLEDGEMENT_DOCUMENT.value())
                .withReasons(toReason(processingResult));
    }
}
