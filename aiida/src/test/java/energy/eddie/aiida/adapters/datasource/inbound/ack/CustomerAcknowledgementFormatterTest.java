// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.aiida.adapters.datasource.inbound.ack;

import energy.eddie.aiida.application.information.ApplicationInformation;
import energy.eddie.aiida.dtos.acknowledgement.CustomerAcknowledgementDto;
import energy.eddie.aiida.dtos.acknowledgement.CustomerAcknowledgementStatus;
import energy.eddie.aiida.models.datasource.mqtt.inbound.InboundDataSource;
import energy.eddie.aiida.models.permission.InboundPermission;
import energy.eddie.aiida.models.permission.dataneed.InboundAiidaLocalDataNeed;
import energy.eddie.aiida.services.ApplicationInformationService;
import energy.eddie.api.agnostic.aiida.AiidaAsset;
import energy.eddie.cim.serde.XmlMessageSerde;
import energy.eddie.cim.testing.XmlValidator;
import energy.eddie.cim.v1_12.StandardReasonCodeTypeList;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CustomerAcknowledgementFormatterTest {
    @Test
    void convert_producesValidCimAcknowledgementWithRoutingReferenceAndResult() throws Exception {
        var permissionId = UUID.randomUUID();
        var dataSourceId = UUID.randomUUID();
        var appInfo = mock(ApplicationInformationService.class);
        when(appInfo.applicationInformation()).thenReturn(new ApplicationInformation(UUID.randomUUID(), Instant.EPOCH));
        var dataSource = mock(InboundDataSource.class);
        var permission = mock(InboundPermission.class);
        var dataNeed = mock(InboundAiidaLocalDataNeed.class);
        when(dataSource.permission()).thenReturn(permission);
        when(dataSource.id()).thenReturn(dataSourceId);
        when(dataSource.asset()).thenReturn(AiidaAsset.CONNECTION_AGREEMENT_POINT);
        when(permission.id()).thenReturn(permissionId);
        when(permission.dataNeed()).thenReturn(dataNeed);
        when(dataNeed.dataNeedId()).thenReturn(UUID.randomUUID());
        var formatter = new CustomerAcknowledgementFormatter(appInfo, JsonMapper.builder().build());

        var envelope = formatter.convert(dataSource, new CustomerAcknowledgementDto(
                permissionId, "document-1", 2, CustomerAcknowledgementStatus.REJECTED, "EMS rejected it"));

        assertThat(envelope.getMessageDocumentHeader().getMetaInformation().getRequestPermissionId())
                .isEqualTo(permissionId.toString());
        assertThat(envelope.getMarketDocument().getReceivedMarketDocumentMRID()).isEqualTo("document-1");
        assertThat(envelope.getMarketDocument().getReceivedMarketDocumentRevisionNumber()).isEqualTo("2");
        assertThat(envelope.getMarketDocument().getReasons().getFirst().getCode())
                .isEqualTo(StandardReasonCodeTypeList.MESSAGE_FULLY_REJECTED.value());
        assertThat(envelope.getMarketDocument().getReasons().getFirst().getText()).isEqualTo("EMS rejected it");
        assertThat(XmlValidator.validateV112AcknowledgementMarketDocument(new XmlMessageSerde().serialize(envelope)))
                .isTrue();
    }
}
