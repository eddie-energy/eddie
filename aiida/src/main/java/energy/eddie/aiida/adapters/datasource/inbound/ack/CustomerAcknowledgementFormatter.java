// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.aiida.adapters.datasource.inbound.ack;

import energy.eddie.aiida.dtos.acknowledgement.CustomerAcknowledgementDto;
import energy.eddie.aiida.dtos.acknowledgement.CustomerAcknowledgementStatus;
import energy.eddie.aiida.models.datasource.mqtt.inbound.InboundDataSource;
import energy.eddie.aiida.models.record.InboundProcessingResult;
import energy.eddie.aiida.services.ApplicationInformationService;
import energy.eddie.cim.v1_12.LocalCodingSchemeType;
import energy.eddie.cim.v1_12.StandardMessageTypeList;
import energy.eddie.cim.v1_12.StandardRoleTypeList;
import energy.eddie.cim.v1_12.ack.AcknowledgementEnvelope;
import energy.eddie.cim.v1_12.ack.AcknowledgementMarketDocument;
import energy.eddie.cim.v1_12.ack.MessageDocumentHeader;
import energy.eddie.cim.v1_12.ack.PartyIDString;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.time.ZonedDateTime;
import java.util.UUID;

@Component
public class CustomerAcknowledgementFormatter extends BaseAcknowledgementFormatter {
    public CustomerAcknowledgementFormatter(
            ApplicationInformationService applicationInformationService,
            ObjectMapper objectMapper
    ) {
        super(applicationInformationService, objectMapper);
    }

    public AcknowledgementEnvelope convert(InboundDataSource dataSource, CustomerAcknowledgementDto acknowledgement) {
        var now = ZonedDateTime.now(UTC);
        var status = acknowledgement.status() == CustomerAcknowledgementStatus.ACCEPTED
                ? InboundProcessingResult.Status.ACCEPTED
                : InboundProcessingResult.Status.REJECTED;
        var result = new InboundProcessingResult(status, acknowledgement.reason());
        var header = new MessageDocumentHeader()
                .withCreationDateTime(now)
                .withMetaInformation(toMetaInformation(dataSource, null));
        var document = new AcknowledgementMarketDocument()
                .withMRID(UUID.randomUUID().toString())
                .withCreatedDateTime(now)
                .withSenderMarketParticipantMRID(new PartyIDString()
                                                         .withCodingScheme(LocalCodingSchemeType.AIIDA.value())
                                                         .withValue(truncateUUID(aiidaId)))
                .withSenderMarketParticipantMarketRoleType(StandardRoleTypeList.CONSUMER.value())
                .withReceiverMarketParticipantMRID(new PartyIDString()
                                                           .withCodingScheme(LocalCodingSchemeType.AIIDA.value())
                                                           .withValue(""))
                .withReceivedMarketDocumentMRID(acknowledgement.documentId())
                .withReceivedMarketDocumentRevisionNumber(Integer.toString(acknowledgement.revisionNumber()))
                .withReceivedMarketDocumentType(StandardMessageTypeList.ACKNOWLEDGEMENT_DOCUMENT.value())
                .withReasons(toReason(result));
        return new AcknowledgementEnvelope()
                .withMessageDocumentHeader(header)
                .withMarketDocument(document);
    }
}
