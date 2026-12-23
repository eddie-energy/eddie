// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.aiida.adapters.datasource.inbound.ack.opaque;

import energy.eddie.aiida.application.information.ApplicationInformation;
import energy.eddie.aiida.config.AiidaConfiguration;
import energy.eddie.aiida.config.CimConfiguration;
import energy.eddie.aiida.models.datasource.mqtt.inbound.InboundDataSource;
import energy.eddie.aiida.models.permission.InboundPermission;
import energy.eddie.aiida.models.permission.dataneed.InboundAiidaLocalDataNeed;
import energy.eddie.aiida.models.record.InboundProcessingResult;
import energy.eddie.aiida.models.record.InboundRecord;
import energy.eddie.aiida.services.ApplicationInformationService;
import energy.eddie.api.agnostic.aiida.AiidaAsset;
import energy.eddie.cim.serde.SerdeInitializationException;
import energy.eddie.cim.serde.SerializationException;
import energy.eddie.cim.serde.XmlMessageSerde;
import energy.eddie.cim.testing.XmlValidator;
import energy.eddie.cim.v1_12.StandardCodingSchemeTypeList;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.time.ZonedDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OpaqueAckFormatterStrategyTest {
    private static final UUID AIIDA_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID EDDIE_ID = UUID.fromString("62831e2c-a01c-41b8-9db6-3f51670df7a5");
    private static final UUID DATA_SOURCE_ID = UUID.fromString("00000000-0000-0000-0000-000000000000");
    private static final String CONNECTION_ID = "1";
    private static final UUID PERMISSION_ID = UUID.fromString("00213495-bdbf-4497-8695-5d811e45aa64");
    private static final UUID DATA_NEED_ID = UUID.fromString("5dc71d7e-e8cd-4403-a3a8-d3c095c97a12");
    private static final UUID MESSAGE_ID = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final String TIMESTAMP_STRING = "2024-01-01T12:00:00Z";
    private static final ZonedDateTime TIMESTAMP = ZonedDateTime.parse(TIMESTAMP_STRING);

    private static final String PAYLOAD = """
            {
              "regionConnectorId":"aiida",
              "permissionId":"%s",
              "connectionId":"%s",
              "dataNeedId":"%s",
              "messageId":"%s",
              "timestamp":"%s",
              "payload":"test-payload"
            }
            """.formatted(PERMISSION_ID.toString(),
                          CONNECTION_ID,
                          DATA_NEED_ID.toString(),
                          MESSAGE_ID.toString(),
                          TIMESTAMP_STRING);

    @Mock
    private ApplicationInformationService applicationInformationService;
    @Mock
    private InboundPermission permission;
    @Mock
    private InboundAiidaLocalDataNeed dataNeed;
    @Mock
    private InboundDataSource inboundDataSource;
    @Mock
    private InboundRecord inboundRecord;

    private OpaqueAckFormatterStrategy strategy;

    @BeforeEach
    void setUp() {
        var builder = JsonMapper.builder();
        new AiidaConfiguration().objectMapperCustomizer().customize(builder);
        ObjectMapper objectMapper = builder.build();

        when(applicationInformationService.applicationInformation())
                .thenReturn(new ApplicationInformation(AIIDA_ID, Instant.EPOCH));
        strategy = new OpaqueAckFormatterStrategy(applicationInformationService,
                                                    new CimConfiguration(StandardCodingSchemeTypeList.AUSTRIA_NATIONAL_CODING_SCHEME),
                                                    objectMapper);

        when(inboundRecord.dataSource()).thenReturn(inboundDataSource);

        when(inboundDataSource.countryCode()).thenReturn("ES");
        when(inboundDataSource.id()).thenReturn(DATA_SOURCE_ID);
        when(inboundDataSource.asset()).thenReturn(AiidaAsset.CONNECTION_AGREEMENT_POINT);
        when(inboundDataSource.meterId()).thenReturn("test-meter-id");
        when(inboundDataSource.operatorId()).thenReturn("test-operator-id");
        when(inboundDataSource.permission()).thenReturn(permission);

        when(permission.id()).thenReturn(PERMISSION_ID);
        when(permission.dataNeed()).thenReturn(dataNeed);
        when(permission.eddieId()).thenReturn(EDDIE_ID);
        when(permission.eddieCodingScheme()).thenReturn(StandardCodingSchemeTypeList.DENMARK_NATIONAL_CODING_SCHEME);

        when(dataNeed.dataNeedId()).thenReturn(DATA_NEED_ID);
    }

    @Test
    void convert_convertsInboundRecordToAcknowledgementEnvelope() throws SerdeInitializationException, SerializationException {
        when(inboundRecord.payload()).thenReturn(PAYLOAD);
        var serde = new XmlMessageSerde();

        // When
        var envelope = strategy.convert(inboundRecord, InboundProcessingResult.accepted());

        // Then
        var header = envelope.getMessageDocumentHeader();
        var metaInfo = header.getMetaInformation();
        var asset = metaInfo.getAsset();
        var marketDocument = envelope.getMarketDocument();
        var xml = serde.serialize(envelope);
        assertTrue(XmlValidator.validateV112AcknowledgementMarketDocument(xml));

        assertAll(
                () -> assertNotNull(header.getCreationDateTime()),
                () -> assertEquals(CONNECTION_ID, metaInfo.getConnectionId()),
                () -> assertEquals(PERMISSION_ID.toString(), metaInfo.getRequestPermissionId()),
                () -> assertEquals(DATA_NEED_ID.toString(), metaInfo.getDataNeedId()),
                () -> assertEquals("acknowledgement-market-document", metaInfo.getDocumentType()),
                () -> assertEquals(AIIDA_ID.toString(), metaInfo.getFinalCustomerId()),
                () -> assertEquals(DATA_SOURCE_ID.toString(), metaInfo.getDataSourceId()),
                () -> assertEquals("ES", metaInfo.getRegionCountry()),
                () -> assertEquals("aiida", metaInfo.getRegionConnector()),
                () -> assertEquals("NAT", marketDocument.getSenderMarketParticipantMRID().getCodingScheme()),
                () -> assertEquals("AAAAAAAAAAAAAAAA", marketDocument.getSenderMarketParticipantMRID().getValue()),
                () -> assertEquals("NDK", marketDocument.getReceiverMarketParticipantMRID().getCodingScheme()),
                () -> assertEquals("YoMeLKAcQbidtj9R", marketDocument.getReceiverMarketParticipantMRID().getValue())
        );

        assertAll(
                () -> assertEquals("CONNECTION-AGREEMENT-POINT", asset.getType()),
                () -> assertEquals("test-meter-id", asset.getMeterId()),
                () -> assertEquals("test-operator-id", asset.getOperatorId())
        );

        assertAll(
                () -> assertNotNull(marketDocument.getCreatedDateTime()),
                () -> assertNotNull(marketDocument.getMRID()),
                () -> assertEquals(TIMESTAMP, marketDocument.getReceivedMarketDocumentCreatedDateTime()),
                () -> assertEquals(MESSAGE_ID.toString(), marketDocument.getReceivedMarketDocumentMRID())
        );
    }
}
