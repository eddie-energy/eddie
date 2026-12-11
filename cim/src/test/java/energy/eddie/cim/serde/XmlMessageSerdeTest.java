// SPDX-FileCopyrightText: 2024-2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.cim.serde;

import energy.eddie.cim.CommonInformationModelVersions;
import energy.eddie.cim.agnostic.ConnectionStatusMessage;
import energy.eddie.cim.agnostic.PermissionProcessStatus;
import energy.eddie.cim.agnostic.SimpleDataSourceInformation;
import energy.eddie.cim.testing.XmlValidator;
import energy.eddie.cim.v0_82.ap.*;
import energy.eddie.cim.v0_82.ap.CommodityKind;
import energy.eddie.cim.v0_82.ap.DirectionTypeList;
import energy.eddie.cim.v0_82.pmd.*;
import energy.eddie.cim.v0_82.pmd.ESMPDateTimeIntervalComplexType;
import energy.eddie.cim.v0_82.pmd.ProcessTypeList;
import energy.eddie.cim.v0_82.pmd.TimeSeriesComplexType;
import energy.eddie.cim.v0_82.vhd.*;
import energy.eddie.cim.v0_82.vhd.CodingSchemeTypeList;
import energy.eddie.cim.v0_82.vhd.MeasurementPointIDStringComplexType;
import energy.eddie.cim.v0_91_08.RTREnvelope;
import energy.eddie.cim.v1_04.*;
import energy.eddie.cim.v1_04.vhd.ESMPDateTimeInterval;
import energy.eddie.cim.v1_04.vhd.TimeSeries;
import energy.eddie.cim.v1_04.vhd.VHDEnvelope;
import energy.eddie.cim.v1_04.vhd.VHDMarketDocument;
import energy.eddie.cim.v1_12.ack.AcknowledgementMarketDocument;
import energy.eddie.cim.v1_12.ack.Reason;
import energy.eddie.cim.v1_12.ack.TimePeriod;
import energy.eddie.cim.v1_12.esr.*;
import energy.eddie.cim.v1_12.rtd.Quantity;
import energy.eddie.cim.v1_12.rtd.RTDMarketDocument;
import org.junit.jupiter.api.Test;
import org.xmlunit.builder.Input;
import org.xmlunit.xpath.JAXPXPathEngine;
import tools.jackson.databind.node.NullNode;

import javax.xml.datatype.DatatypeFactory;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class XmlMessageSerdeTest {

    @Test
    void testSerialize_producesCIMCompliantPermissionMarketDocument() throws SerdeInitializationException, SerializationException {
        // Given
        var dateTime = ZonedDateTime.of(2024, 1, 1, 0, 0, 0, 0, ZoneOffset.UTC);
        var document = new PermissionEnvelope()
                .withMessageDocumentHeader(
                        new energy.eddie.cim.v0_82.pmd.MessageDocumentHeaderComplexType()
                                .withCreationDateTime(dateTime)
                                .withMessageDocumentHeaderMetaInformation(
                                        new energy.eddie.cim.v0_82.pmd.MessageDocumentHeaderMetaInformationComplexType()
                                                .withPermissionid("pid")
                                                .withConnectionid("cid")
                                                .withDataNeedid("dnid")
                                                .withDataType("permission-market-document")
                                                .withMessageDocumentHeaderRegion(
                                                        new energy.eddie.cim.v0_82.pmd.MessageDocumentHeaderRegionComplexType()
                                                                .withConnector("at-ed")
                                                                .withCountry(energy.eddie.cim.v0_82.pmd.CodingSchemeTypeList.AUSTRIA_NATIONAL_CODING_SCHEME)
                                                )
                                )
                )
                .withPermissionMarketDocument(
                        new PermissionMarketDocumentComplexType()
                                .withMRID("mrid")
                                .withRevisionNumber(CommonInformationModelVersions.V0_82.version())
                                .withCreatedDateTime("2024-01-01T00:00:00Z")
                                .withType(energy.eddie.cim.v0_82.pmd.MessageTypeList.PERMISSION_ADMINISTRATION_DOCUMENT)
                                .withDescription("bla")
                                .withSenderMarketParticipantMarketRoleType(energy.eddie.cim.v0_82.pmd.RoleTypeList.PERMISSION_ADMINISTRATOR)
                                .withSenderMarketParticipantMRID(
                                        new energy.eddie.cim.v0_82.pmd.PartyIDStringComplexType()
                                                .withCodingScheme(energy.eddie.cim.v0_82.pmd.CodingSchemeTypeList.AUSTRIA_NATIONAL_CODING_SCHEME)
                                                .withValue("EDA")
                                )
                                .withReceiverMarketParticipantMarketRoleType(energy.eddie.cim.v0_82.pmd.RoleTypeList.PARTY_CONNECTED_TO_GRID)
                                .withReceiverMarketParticipantMRID(
                                        new energy.eddie.cim.v0_82.pmd.PartyIDStringComplexType()
                                                .withCodingScheme(energy.eddie.cim.v0_82.pmd.CodingSchemeTypeList.AUSTRIA_NATIONAL_CODING_SCHEME)
                                                .withValue("eligible-party")
                                )
                                .withProcessProcessType(ProcessTypeList.REALISED)
                                .withPeriodTimeInterval(
                                        new ESMPDateTimeIntervalComplexType()
                                                .withStart("2024-01-01T00:00Z")
                                                .withEnd("2024-01-01T00:00Z")
                                )
                                .withPermissionList(
                                        new PermissionMarketDocumentComplexType.PermissionList()
                                                .withPermissions(
                                                        new PermissionComplexType()
                                                                .withPermissionMRID("pmRID")
                                                                .withCreatedDateTime("2024-01-01T00:00:00Z")
                                                                .withMarketEvaluationPointMRID(
                                                                        new energy.eddie.cim.v0_82.pmd.MeasurementPointIDStringComplexType()
                                                                                .withCodingScheme(energy.eddie.cim.v0_82.pmd.CodingSchemeTypeList.AUSTRIA_NATIONAL_CODING_SCHEME)
                                                                                .withValue("AT00")
                                                                )
                                                                .withTransmissionSchedule("PT1D")
                                                                .withTimeSeriesList(
                                                                        new PermissionComplexType.TimeSeriesList()
                                                                                .withTimeSeries(
                                                                                        new TimeSeriesComplexType()
                                                                                                .withMRID("tmRID")
                                                                                )
                                                                )
                                                                .withMktActivityRecordList(
                                                                        new PermissionComplexType.MktActivityRecordList()
                                                                                .withMktActivityRecords(
                                                                                        new MktActivityRecordComplexType()
                                                                                                .withMRID("mrID")
                                                                                                .withDescription(
                                                                                                        "ACCEPTED")
                                                                                                .withType("at-eda")
                                                                                                .withCreatedDateTime(
                                                                                                        "2024-01-01T00:00:00Z")
                                                                                                .withStatus(
                                                                                                        StatusTypeList.A07)
                                                                                )
                                                                )
                                                                .withReasonList(new PermissionComplexType.ReasonList())
                                                )
                                )
                );
        var serde = new XmlMessageSerde();


        // When
        var res = serde.serialize(document);
        var valid = XmlValidator.validatePermissionMarketDocument(new String(res, StandardCharsets.UTF_8));
        var count = countExplicitNamespaces(res);

        // Then
        assertTrue(valid);
        assertEquals(1, count);
    }

    @Test
    void testSerialize_producesCIMCompliantAccountingPointMarketDocument() throws SerdeInitializationException, SerializationException {
        // Given
        var dateTime = ZonedDateTime.of(2024, 1, 1, 0, 0, 0, 0, ZoneOffset.UTC);
        var document = new AccountingPointEnvelope()
                .withMessageDocumentHeader(
                        new energy.eddie.cim.v0_82.ap.MessageDocumentHeaderComplexType()
                                .withCreationDateTime(dateTime)
                                .withMessageDocumentHeaderMetaInformation(
                                        new energy.eddie.cim.v0_82.ap.MessageDocumentHeaderMetaInformationComplexType()
                                                .withPermissionid("pid")
                                                .withConnectionid("cid")
                                                .withDataNeedid("dnid")
                                                .withDataType("permission-market-document")
                                                .withMessageDocumentHeaderRegion(
                                                        new energy.eddie.cim.v0_82.ap.MessageDocumentHeaderRegionComplexType()
                                                                .withConnector("at-ed")
                                                                .withCountry(energy.eddie.cim.v0_82.ap.CodingSchemeTypeList.AUSTRIA_NATIONAL_CODING_SCHEME)
                                                )
                                )
                )
                .withAccountingPointMarketDocument(
                        new AccountingPointMarketDocumentComplexType()
                                .withMRID("mrid")
                                .withRevisionNumber(CommonInformationModelVersions.V0_82.version())
                                .withCreatedDateTime("2024-01-01T00:00:00Z")
                                .withType(energy.eddie.cim.v0_82.ap.MessageTypeList.ACCOUNTING_POINT_MASTER_DATA)
                                .withDescription("bla")
                                .withSenderMarketParticipantMarketRoleType(energy.eddie.cim.v0_82.ap.RoleTypeList.METER_ADMINISTRATOR)
                                .withSenderMarketParticipantMRID(
                                        new energy.eddie.cim.v0_82.ap.PartyIDStringComplexType()
                                                .withCodingScheme(energy.eddie.cim.v0_82.ap.CodingSchemeTypeList.AUSTRIA_NATIONAL_CODING_SCHEME)
                                                .withValue("EDA")
                                )
                                .withReceiverMarketParticipantMarketRoleType(energy.eddie.cim.v0_82.ap.RoleTypeList.PARTY_CONNECTED_TO_GRID)
                                .withReceiverMarketParticipantMRID(
                                        new energy.eddie.cim.v0_82.ap.PartyIDStringComplexType()
                                                .withCodingScheme(energy.eddie.cim.v0_82.ap.CodingSchemeTypeList.AUSTRIA_NATIONAL_CODING_SCHEME)
                                                .withValue("eligible-party")
                                )
                                .withAccountingPointList(
                                        new AccountingPointMarketDocumentComplexType.AccountingPointList()
                                                .withAccountingPoints(
                                                        new AccountingPointComplexType()
                                                                .withMRID(
                                                                        new energy.eddie.cim.v0_82.ap.MeasurementPointIDStringComplexType()
                                                                                .withCodingScheme(energy.eddie.cim.v0_82.ap.CodingSchemeTypeList.AUSTRIA_NATIONAL_CODING_SCHEME)
                                                                                .withValue("EDA")
                                                                )
                                                                .withMeterReadingResolution("PT15M")
                                                                .withGridAgreementType("contract")
                                                                .withName("John Doe")
                                                                .withAdministrativeStatus("allowed")
                                                                .withFlexibilityContract(false)
                                                                .withResolution("PT15M")
                                                                .withCommodity(CommodityKind.ELECTRICITYPRIMARYMETERED)
                                                                .withEnergyCommunity("none")
                                                                .withDirection(DirectionTypeList.UP)
                                                                .withGenerationType("electricity")
                                                                .withLoadProfileType("none")
                                                                .withSupplyStatus("available")
                                                                .withTariffClassDSO("tariff")
                                                                .withContractPartyList(
                                                                        new AccountingPointComplexType.ContractPartyList()
                                                                                .withContractParties(
                                                                                        new ContractPartyComplexType()
                                                                                                .withContractPartyRole(
                                                                                                        ContractPartyRoleType.INVOICE)
                                                                                                .withEmail(
                                                                                                        "john@doe.com")
                                                                                )
                                                                )
                                                                .withAddressList(
                                                                        new AccountingPointComplexType.AddressList()
                                                                                .withAddresses(
                                                                                        new AddressComplexType()
                                                                                                .withAddressRole(
                                                                                                        AddressRoleType.INVOICE)
                                                                                                .withCityName("Vienna")
                                                                                                .withPostalCode("1010")
                                                                                                .withStreetName(
                                                                                                        "Stephansplatz")
                                                                                                .withBuildingNumber("1")
                                                                                )
                                                                )
                                                )
                                )
                );
        var serde = new XmlMessageSerde();

        // When
        var res = serde.serialize(document);
        var valid = XmlValidator.validateAccountingPointMarketDocument(new String(res, StandardCharsets.UTF_8));
        var count = countExplicitNamespaces(res);

        // Then
        assertTrue(valid);
        assertEquals(1, count);
    }

    @Test
    void testSerialize_producesCIMCompliantValidatedHistoricalDataMarketDocument() throws SerdeInitializationException, SerializationException {
        // Given
        var dateTime = ZonedDateTime.of(2024, 1, 1, 0, 0, 0, 0, ZoneOffset.UTC);
        var document = new ValidatedHistoricalDataEnvelope()
                .withMessageDocumentHeader(
                        new energy.eddie.cim.v0_82.vhd.MessageDocumentHeaderComplexType()
                                .withCreationDateTime(dateTime)
                                .withMessageDocumentHeaderMetaInformation(
                                        new energy.eddie.cim.v0_82.vhd.MessageDocumentHeaderMetaInformationComplexType()
                                                .withPermissionid("pid")
                                                .withConnectionid("cid")
                                                .withDataNeedid("dnid")
                                                .withDataType("permission-market-document")
                                                .withMessageDocumentHeaderRegion(
                                                        new energy.eddie.cim.v0_82.vhd.MessageDocumentHeaderRegionComplexType()
                                                                .withConnector("at-ed")
                                                                .withCountry(CodingSchemeTypeList.AUSTRIA_NATIONAL_CODING_SCHEME)
                                                )
                                )
                )
                .withValidatedHistoricalDataMarketDocument(
                        new ValidatedHistoricalDataMarketDocumentComplexType()
                                .withMRID("MRID")
                                .withCreatedDateTime("2024-01-01T00:00:00Z")
                                .withDescription("")
                                .withRevisionNumber(CommonInformationModelVersions.V0_82.version())
                                .withType(energy.eddie.cim.v0_82.vhd.MessageTypeList.MARKET_RESULT_DOCUMENT)
                                .withDescription("bla")
                                .withSenderMarketParticipantMarketRoleType(energy.eddie.cim.v0_82.vhd.RoleTypeList.METERING_POINT_ADMINISTRATOR)
                                .withSenderMarketParticipantMRID(
                                        new energy.eddie.cim.v0_82.vhd.PartyIDStringComplexType()
                                                .withCodingScheme(CodingSchemeTypeList.AUSTRIA_NATIONAL_CODING_SCHEME)
                                                .withValue("EDA")
                                )
                                .withReceiverMarketParticipantMarketRoleType(energy.eddie.cim.v0_82.vhd.RoleTypeList.PARTY_CONNECTED_TO_GRID)
                                .withReceiverMarketParticipantMRID(
                                        new energy.eddie.cim.v0_82.vhd.PartyIDStringComplexType()
                                                .withCodingScheme(CodingSchemeTypeList.AUSTRIA_NATIONAL_CODING_SCHEME)
                                                .withValue("eligible-party")
                                )
                                .withProcessProcessType(energy.eddie.cim.v0_82.vhd.ProcessTypeList.REALISED)
                                .withPeriodTimeInterval(
                                        new energy.eddie.cim.v0_82.vhd.ESMPDateTimeIntervalComplexType()
                                                .withStart("2024-01-01T00:00Z")
                                                .withEnd("2024-01-01T00:00Z")
                                )
                                .withTimeSeriesList(
                                        new ValidatedHistoricalDataMarketDocumentComplexType.TimeSeriesList()
                                                .withTimeSeries(
                                                        new energy.eddie.cim.v0_82.vhd.TimeSeriesComplexType()
                                                                .withMRID("MRID")
                                                                .withProduct(EnergyProductTypeList.ACTIVE_ENERGY)
                                                                .withBusinessType(BusinessTypeList.MAXIMUM_VALUE_OF_DC_FLOW)
                                                                .withVersion(CommonInformationModelVersions.V0_82.version())
                                                                .withFlowDirectionDirection(energy.eddie.cim.v0_82.vhd.DirectionTypeList.UP)
                                                                .withMarketEvaluationPointMRID(
                                                                        new MeasurementPointIDStringComplexType()
                                                                                .withCodingScheme(CodingSchemeTypeList.AUSTRIA_NATIONAL_CODING_SCHEME)
                                                                                .withValue("ID")
                                                                )
                                                                .withMarketEvaluationPointMeterReadingsMRID(
                                                                        new ResourceIDStringComplexType()
                                                                                .withCodingScheme("AT")
                                                                                .withValue("ID")
                                                                )
                                                                .withMarketEvaluationPointMeterReadingsReadingsMRID(
                                                                        new ResourceIDStringComplexType()
                                                                                .withCodingScheme("AT")
                                                                                .withValue("ID")
                                                                )
                                                                .withMarketEvaluationPointMeterReadingsReadingsReadingTypeAccumulate(
                                                                        AccumulationKind.DELTADATA
                                                                )
                                                                .withMarketEvaluationPointMeterReadingsReadingsReadingTypeAggregation(
                                                                        AggregateKind.AVERAGE
                                                                )
                                                                .withMarketEvaluationPointMeterReadingsReadingsReadingTypeCommodity(
                                                                        energy.eddie.cim.v0_82.vhd.CommodityKind.ELECTRICITYPRIMARYMETERED
                                                                )
                                                                .withMarketEvaluationPointUsagePointLocationGeoInfoReference(
                                                                        "ref")
                                                                .withEnergyMeasurementUnitName(UnitOfMeasureTypeList.KILOWATT_HOUR)
                                                                .withEnergyQualityMeasurementUnitName(
                                                                        UnitOfMeasureTypeList.KILOWATT_HOUR)
                                                                .withRegistrationDateAndOrTimeDateTime(
                                                                        new DateAndOrTimeComplexType()
                                                                                .withDateTime(dateTime)
                                                                )
                                                                .withRegisteredResource(
                                                                        new RegisteredResourceComplexType()
                                                                                .withMRID("MRID")
                                                                                .withName("name")
                                                                                .withDescription("description")
                                                                                .withFuelFuel(FuelTypeList.FOSSIL_GASEOUS_UNSPECIFIED)
                                                                                .withLocationMRID("mrid")
                                                                                .withLocationName("name")
                                                                                .withLocationPositionPointsSequenceNumber(
                                                                                        BigInteger.ZERO
                                                                                )
                                                                                .withLocationPositionPointsXPosition("x")
                                                                                .withLocationPositionPointsYPosition("y")
                                                                                .withLocationPositionPointsZPosition("z")
                                                                                .withLocationCoordinateSystemCrsUrn(
                                                                                        "URN")
                                                                                .withPSRTypePsrType("psr")
                                                                                .withResourceCapacityList(
                                                                                        new RegisteredResourceComplexType.ResourceCapacityList()
                                                                                )
                                                                )
                                                                .withInDomainMRID(
                                                                        new AreaIDStringComplexType()
                                                                                .withCodingScheme(CodingSchemeTypeList.AUSTRIA_NATIONAL_CODING_SCHEME)
                                                                                .withValue("id")
                                                                )
                                                                .withOutDomainMRID(
                                                                        new AreaIDStringComplexType()
                                                                                .withCodingScheme(CodingSchemeTypeList.AUSTRIA_NATIONAL_CODING_SCHEME)
                                                                                .withValue("id")
                                                                )
                                                                .withSeriesPeriodList(
                                                                        new energy.eddie.cim.v0_82.vhd.TimeSeriesComplexType.SeriesPeriodList()
                                                                )
                                                                .withReasonList(
                                                                        new energy.eddie.cim.v0_82.vhd.TimeSeriesComplexType.ReasonList()
                                                                                .withReasons(
                                                                                        new energy.eddie.cim.v0_82.vhd.ReasonComplexType()
                                                                                                .withCode(energy.eddie.cim.v0_82.vhd.ReasonCodeTypeList.ERRORS_NOT_SPECIFICALLY_IDENTIFIED)
                                                                                                .withText("")
                                                                                )
                                                                )

                                                )
                                )
                );
        var serde = new XmlMessageSerde();

        // When
        var res = serde.serialize(document);
        var valid = XmlValidator.validateValidatedHistoricalMarketDocument(new String(res, StandardCharsets.UTF_8));
        var count = countExplicitNamespaces(res);

        // Then
        assertTrue(valid);
        assertEquals(1, count);
    }

    @Test
    void testSerialize_unknownObject_serializesWithFallback() throws SerdeInitializationException, SerializationException {
        // Given
        var serde = new XmlMessageSerde();
        var message = Map.of("key", "value");
        //language=XML
        var expected = """
                <Map1><key>value</key></Map1>
                """.trim();

        // When
        var res = serde.serialize(message);

        // Then
        assertEquals(expected, new String(res, StandardCharsets.UTF_8));
    }

    @Test
    void testDeserialize_deserializesCIMType() throws SerdeInitializationException, DeserializationException {
        // Given
        var serde = new XmlMessageSerde();
        //language=XML
        var pmd = """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <Permission_Envelope xmlns="http://www.eddie.energy/Consent/EDD02/20240125"  >
                  <MessageDocumentHeader>
                    <creationDateTime>2024-01-01T00:00:00.000Z</creationDateTime>
                    <MessageDocumentHeader_MetaInformation>
                      <connectionid>cid</connectionid>
                      <permissionid>pid</permissionid>
                      <dataNeedid>dnid</dataNeedid>
                      <dataType>permission-market-document</dataType>
                      <MessageDocumentHeader_Region>
                        <connector>at-ed</connector>
                        <country>NAT</country>
                      </MessageDocumentHeader_Region>
                    </MessageDocumentHeader_MetaInformation>
                  </MessageDocumentHeader>
                  <Permission_MarketDocument>
                    <mRID>mrid</mRID>
                    <revisionNumber>0.82</revisionNumber>
                    <type>Z04</type>
                    <createdDateTime>2024-01-01T00:00:00Z</createdDateTime>
                    <description>bla</description>
                    <sender_MarketParticipant.mRID>
                      <codingScheme>NAT</codingScheme>
                      <value>EDA</value>
                    </sender_MarketParticipant.mRID>
                    <sender_MarketParticipant.marketRole.type>A50</sender_MarketParticipant.marketRole.type>
                    <receiver_MarketParticipant.mRID>
                      <codingScheme>NAT</codingScheme>
                      <value>eligible-party</value>
                    </receiver_MarketParticipant.mRID>
                    <receiver_MarketParticipant.marketRole.type>A20</receiver_MarketParticipant.marketRole.type>
                    <process.processType>A16</process.processType>
                    <period.timeInterval>
                      <start>2024-01-01T00:00Z</start>
                      <end>2024-01-01T00:00Z</end>
                    </period.timeInterval>
                    <PermissionList>
                      <Permission>
                        <permission.mRID>pmRID</permission.mRID>
                        <createdDateTime>2024-01-01T00:00:00Z</createdDateTime>
                        <transmissionSchedule>PT1D</transmissionSchedule>
                        <marketEvaluationPoint.mRID>
                          <codingScheme>NAT</codingScheme>
                          <value>AT00</value>
                        </marketEvaluationPoint.mRID>
                        <TimeSeriesList>
                          <TimeSeries>
                            <mRID>tmRID</mRID>
                          </TimeSeries>
                        </TimeSeriesList>
                        <MktActivityRecordList>
                          <MktActivityRecord>
                            <mRID>mrID</mRID>
                            <createdDateTime>2024-01-01T00:00:00Z</createdDateTime>
                            <description>ACCEPTED</description>
                            <type>at-eda</type>
                            <status>Activated</status>
                          </MktActivityRecord>
                        </MktActivityRecordList>
                        <ReasonList/>
                      </Permission>
                    </PermissionList>
                  </Permission_MarketDocument>
                </Permission_Envelope>
                """;

        // When
        var res = serde.deserialize(pmd.getBytes(StandardCharsets.UTF_8), PermissionEnvelope.class);

        // Then
        assertNotNull(res);
    }

    @Test
    void testSerialize_producesCIMCompliantRTREnvelope() throws SerdeInitializationException, SerializationException {
        // Given
        var dateTime = ZonedDateTime.of(2024, 1, 1, 0, 0, 0, 0, ZoneOffset.UTC);
        var document = new RTREnvelope()
                .withMarketDocumentMRID("mrid")
                .withMessageDocumentHeaderCreationDateTime(dateTime)
                .withMessageDocumentHeaderMetaInformationPermissionId("pid")
                .withMessageDocumentHeaderMetaInformationRegionConnector("rc-id")
                .withMarketDocumentPeriodTimeInterval(
                        new energy.eddie.cim.v0_91_08.ESMPDateTimeInterval()
                                .withStart("2024-01-01T00:00Z")
                                .withEnd("2024-01-01T00:00Z")
                );
        var serde = new XmlMessageSerde();

        // When
        var res = serde.serialize(document);
        var valid = XmlValidator.validateRtrEnvelope(new String(res, StandardCharsets.UTF_8));
        var count = countExplicitNamespaces(res);

        // Then
        assertTrue(valid);
        assertEquals(1, count);
    }

    @Test
    void testDeserialize_toNonCimType() throws SerdeInitializationException, DeserializationException {
        // Given
        var serde = new XmlMessageSerde();
        //language=XML
        var message = "<HashMap><key>value</key></HashMap>";

        // When
        var res = serde.deserialize(message.getBytes(StandardCharsets.UTF_8), HashMap.class);

        // Then
        assertEquals(Map.of("key", "value"), res);
    }

    @Test
    void testDeserialize_throwsOnInvalidXML() throws SerdeInitializationException {
        // Given
        var serde = new XmlMessageSerde();
        //language=JSON
        var message = "{\"key\": \"value\" }";

        // When & Then
        assertThrows(DeserializationException.class,
                     () -> serde.deserialize(message.getBytes(StandardCharsets.UTF_8), HashMap.class));
    }

    @Test
    void testSerialize_producesCIM_v1_04_CompliantValidatedHistoricalDataMarketDocument() throws SerdeInitializationException, SerializationException {
        // Given
        var dateTime = ZonedDateTime.of(2024, 1, 1, 0, 0, 0, 0, ZoneOffset.UTC);
        var document = new VHDEnvelope()
                .withMessageDocumentHeaderCreationDateTime(dateTime)
                .withMessageDocumentHeaderMetaInformationPermissionId("pid")
                .withMessageDocumentHeaderMetaInformationConnectionId("cid")
                .withMessageDocumentHeaderMetaInformationDataNeedId("dnid")
                .withMessageDocumentHeaderMetaInformationDocumentType("validated-historical-data-market-document")
                .withMessageDocumentHeaderMetaInformationRegionConnector("at-eda")
                .withMessageDocumentHeaderMetaInformationRegionCountry("at")
                .withMarketDocument(
                        new VHDMarketDocument()
                                .withMRID("MRID")
                                .withCreatedDateTime(dateTime)
                                .withSenderMarketParticipantMarketRoleType(StandardRoleTypeList.METER_ADMINISTRATOR.value())
                                .withDescription("validated-historical-data-market-document")
                                .withType(StandardMessageTypeList.MEASUREMENT_VALUE_DOCUMENT.value())
                                .withRevisionNumber("1")
                                .withSenderMarketParticipantMRID(
                                        new energy.eddie.cim.v1_04.vhd.PartyIDString()
                                                .withCodingScheme(StandardCodingSchemeTypeList.AUSTRIA_NATIONAL_CODING_SCHEME.value())
                                                .withValue("EDA")
                                )
                                .withReceiverMarketParticipantMarketRoleType(StandardRoleTypeList.CONSUMER.value())
                                .withReceiverMarketParticipantMRID(
                                        new energy.eddie.cim.v1_04.vhd.PartyIDString()
                                                .withCodingScheme(StandardCodingSchemeTypeList.AUSTRIA_NATIONAL_CODING_SCHEME.value())
                                                .withValue("eligible-party")
                                )
                                .withProcessProcessType(StandardProcessTypeList.ACCESS_TO_METERED_DATA.value())
                                .withPeriodTimeInterval(
                                        new ESMPDateTimeInterval()
                                                .withStart("2024-01-01T00:00Z")
                                                .withEnd("2024-01-01T00:00Z")
                                )
                                .withTimeSeries(
                                        new TimeSeries()
                                                .withMRID(UUID.randomUUID().toString())
                                                .withVersion("1")
                                                .withFlowDirectionDirection(StandardDirectionTypeList.DOWN.value())
                                                .withProduct(StandardEnergyProductTypeList.ACTIVE_ENERGY.value())
                                                .withMarketEvaluationPointMRID(
                                                        new energy.eddie.cim.v1_04.vhd.MeasurementPointIDString()
                                                                .withCodingScheme(StandardCodingSchemeTypeList.AUSTRIA_NATIONAL_CODING_SCHEME.value())
                                                                .withValue("ID")
                                                )
                                                .withMarketEvaluationPointMeterReadingsMRID(
                                                        new energy.eddie.cim.v1_04.vhd.ResourceIDString()
                                                                .withCodingScheme(StandardCodingSchemeTypeList.AUSTRIA_NATIONAL_CODING_SCHEME.value())
                                                                .withValue("ID")
                                                )
                                                .withMarketEvaluationPointMeterReadingsReadingsMRID(
                                                        new energy.eddie.cim.v1_04.vhd.ResourceIDString()
                                                                .withCodingScheme(StandardCodingSchemeTypeList.AUSTRIA_NATIONAL_CODING_SCHEME.value())
                                                                .withValue("ID")
                                                )
                                                .withMarketEvaluationPointMeterReadingsReadingsReadingTypeAccumulation(
                                                        energy.eddie.cim.v1_04.vhd.AccumulationKind.DELTADATA
                                                )
                                                .withMarketEvaluationPointMeterReadingsReadingsReadingTypeAggregate(
                                                        energy.eddie.cim.v1_04.vhd.AggregateKind.AVERAGE
                                                )
                                                .withMarketEvaluationPointMeterReadingsReadingsReadingTypeCommodity(
                                                        energy.eddie.cim.v1_04.vhd.CommodityKind.ELECTRICITYPRIMARYMETERED
                                                )
                                                .withMarketEvaluationPointUsagePointLocationGeoInfoReference("ref")
                                                .withEnergyMeasurementUnitName(StandardUnitOfMeasureTypeList.KILOWATT_HOUR.value())
                                                .withEnergyQualityMeasurementUnitName(StandardUnitOfMeasureTypeList.KILOWATT_HOUR.value())
                                                .withDateAndOrTimeDateTime(dateTime)
                                                .withRegisteredResourceMRID(
                                                        new energy.eddie.cim.v1_04.vhd.ResourceIDString()
                                                                .withCodingScheme(StandardCodingSchemeTypeList.AUSTRIA_NATIONAL_CODING_SCHEME.value())
                                                                .withValue("MRID")
                                                )
                                                .withRegisteredResourceFuelFuel(StandardFuelTypeList.FOSSIL_GASEOUS_COALDERIVED_GAS.value())
                                                .withRegisteredResourceLocationMRID("mrid")
                                                .withRegisteredResourceName("name")
                                                .withRegisteredResourceDescription("description")
                                                .withRegisteredResourceLocationPositionPointsSequenceNumber(BigInteger.ZERO)
                                                .withRegisteredResourceLocationPositionPointsXPosition("x")
                                                .withRegisteredResourceLocationPositionPointsYPosition("y")
                                                .withRegisteredResourceLocationPositionPointsZPosition("z")
                                                .withRegisteredResourceLocationCoordinateSystemCrsUrn(
                                                        StandardCoordinateSystemTypeList.OSGB36.value())
                                                .withRegisteredResourcePSRTypePsrType(StandardAssetTypeList.AC_LINK.value())
                                                .withReasonCode(StandardReasonCodeTypeList.ACCOUNTING_POINT_TIELINE_TIME_SERIES_MISSING.value())
                                )
                );
        var serde = new XmlMessageSerde();

        // When
        var res = serde.serialize(document);
        var valid = XmlValidator.validateV104ValidatedHistoricalDataMarketDocument(res);
        var count = countExplicitNamespaces(res);

        // Then
        assertTrue(valid);
        assertEquals(1, count);
    }

    @Test
    void testSerialize_producesCIM_v1_12_CompliantEnergySharingReferenceDataMarketDocument() throws SerdeInitializationException, SerializationException {
        // Given
        var dateTime = ZonedDateTime.of(2024, 1, 1, 0, 0, 0, 0, ZoneOffset.UTC);
        var document = new ESRDMDEnvelope()
                .withMessageDocumentHeader(new MessageDocumentHeader())
                .withMarketDocument(
                        new ESRDMDMarketDocument()
                                .withMRID("MRID")
                                .withCreatedDateTime(dateTime)
                                .withSenderMarketParticipantMarketRoleType(StandardRoleTypeList.DISTRIBUTION_SYSTEM_OPERATOR_DSO.value())
                                .withDescription("energy-sharing-reference-data-market-document")
                                .withType(StandardMessageTypeList.NOTIFICATION_DATA_MARKET_DOCUMENT.value())
                                .withRevisionNumber("1")
                                .withReceiverMarketParticipantMarketRoleType(StandardRoleTypeList.ENERGY_SERVICE_COMPANY_ESCO.value())
                                .withSenderMarketParticipantMRID(new energy.eddie.cim.v1_12.esr.PartyIDString()
                                                                         .withCodingScheme(energy.eddie.cim.v1_12.StandardCodingSchemeTypeList.AUSTRIA_NATIONAL_CODING_SCHEME.value())
                                                                         .withValue("AT00000000"))
                                .withReceiverMarketParticipantMRID(new energy.eddie.cim.v1_12.esr.PartyIDString()
                                                                           .withCodingScheme(energy.eddie.cim.v1_12.StandardCodingSchemeTypeList.AUSTRIA_NATIONAL_CODING_SCHEME.value())
                                                                           .withValue("EP00000000"))
                                .withProcessProcessType(energy.eddie.cim.v1_12.StandardProcessTypeList.EXCHANGE_OF_MASTER_DATA.value())
                                .withEnergyCommunities(
                                        new EnergyCommunity()
                                                .withDateFrom(dateTime)
                                                .withMRID("MRID")
                                                .withAccountingPoints(
                                                        new AccountingPoint()
                                                                .withMRID(new MeasurementPointIDString()
                                                                                  .withCodingScheme(energy.eddie.cim.v1_12.StandardCodingSchemeTypeList.AUSTRIA_NATIONAL_CODING_SCHEME.value())
                                                                                  .withValue("MRID"))
                                                                .withMeterReadingResolution(DatatypeFactory.newDefaultInstance()
                                                                                                           .newDuration(
                                                                                                                   true,
                                                                                                                   0,
                                                                                                                   0,
                                                                                                                   0,
                                                                                                                   0,
                                                                                                                   15,
                                                                                                                   0))
                                                                .withGridAgreementType("agreement")
                                                                .withEnergySharingParticipationFactor(BigInteger.TEN)
                                                                .withEnergySharingEnergyDirection(energy.eddie.cim.v1_12.StandardDirectionTypeList.DOWN.value())
                                                )
                                )
                );
        var serde = new XmlMessageSerde();

        // When
        var res = serde.serialize(document);
        var valid = XmlValidator.validateV112EnergySharingReferenceDataMarketDocument(res);
        var count = countExplicitNamespaces(res);

        // Then
        assertTrue(valid);
        assertEquals(1, count);
    }

    @Test
    void testSerialize_producesCIM_v1_12_CompliantValidatedHistoricalDataMarketDocument() throws SerdeInitializationException, SerializationException {
        // Given
        var document = ValidatedHistoricalDataV112TestDocuments.envelope();
        var serde = new XmlMessageSerde();

        // When
        var res = serde.serialize(document);
        var valid = XmlValidator.validateV112ValidatedHistoricalDataMarketDocument(res);
        var count = countExplicitNamespaces(res);

        // Then
        assertTrue(valid);
        assertEquals(1, count);
    }

    @Test
    void testDeserialize_roundTripsCIM_v1_12_ValidatedHistoricalDataMarketDocument() throws SerdeInitializationException, SerializationException, DeserializationException {
        // Given
        var document = ValidatedHistoricalDataV112TestDocuments.envelope();
        var serde = new XmlMessageSerde();
        var bytes = serde.serialize(document);

        // When
        var res = serde.deserialize(bytes, energy.eddie.cim.v1_12.vhd.Envelope.class);

        // Then
        var vhd = res.getVHDMarketDocument();
        assertAll(
                () -> assertEquals("pid", res.getMessageDocumentHeader().getMetaInformation().getRequestPermissionId()),
                () -> assertEquals("mrid", vhd.getMRID()),
                () -> assertEquals(1, vhd.getTimeSeries().size()),
                () -> assertEquals(0, BigDecimal.valueOf(1.5).compareTo(
                        vhd.getTimeSeries().getFirst().getSeriesPeriods().getFirst().getPoints().getFirst().getEnergyQuantity().getQuantity())),
                () -> assertEquals("Total_Active_Energy_Consumed_kWh",
                                   vhd.getTimeSeries().getFirst().getQuantityDefinitions().getFirst().getMRID())
        );
    }

    @Test
    void testSerialize_producesCIMCompliantV1_12RTDEnvelope() throws SerdeInitializationException, SerializationException {
        // Given
        var dateTime = ZonedDateTime.of(2024, 1, 1, 0, 0, 0, 0, ZoneOffset.UTC);
        var document = new energy.eddie.cim.v1_12.rtd.RTDEnvelope()
                .withMessageDocumentHeader(
                        new energy.eddie.cim.v1_12.rtd.MessageDocumentHeader()
                                .withCreationDateTime(dateTime)
                                .withMetaInformation(
                                        new energy.eddie.cim.v1_12.rtd.MetaInformation()
                                                .withConnectionId("1")
                                                .withRequestPermissionId("pid")
                                                .withDataNeedId("dnid")
                                                .withDocumentType("near-real-time-market-document")
                                                .withFinalCustomerId("fcid")
                                                .withDataSourceId("dsid")
                                                .withRegionConnector("aiida")
                                                .withRegionCountry("AT")
                                                .withAsset(
                                                        new energy.eddie.cim.v1_12.rtd.Asset()
                                                                .withType("CONNECTION-AGREEMENT-POINT")
                                                )
                                )
                )
                .withMarketDocument(
                        new RTDMarketDocument()
                                .withMRID("MRID")
                                .withCreatedDateTime(dateTime)
                                .withTimeSeries(
                                        new energy.eddie.cim.v1_12.rtd.TimeSeries()
                                                .withVersion("1")
                                                .withDateAndOrTimeDateTime(dateTime)
                                                .withQuantities(
                                                        new Quantity()
                                                                .withQuantity(BigDecimal.valueOf(0.117))
                                                                .withType(energy.eddie.cim.v1_12.rtd.QuantityTypeKind.INSTANTANEOUS_ACTIVE_POWER_CONSUMPTION_KW)
                                                                .withQuality(energy.eddie.cim.v1_12.StandardQualityTypeList.AS_PROVIDED.value())
                                                )
                                                .withRegisteredResourceMRID(
                                                        new energy.eddie.cim.v1_12.rtd.ResourceIDString()
                                                                .withCodingScheme(energy.eddie.cim.v1_12.StandardCodingSchemeTypeList.AUSTRIA_NATIONAL_CODING_SCHEME.value())
                                                                .withValue("MRID")
                                                )
                                )
                );
        var serde = new XmlMessageSerde();

        // When
        var res = serde.serialize(document);
        var valid = XmlValidator.validateV112NearRealTimeDataMarketDocument(res);
        var count = countExplicitNamespaces(res);

        // Then
        assertTrue(valid);
        assertEquals(1, count);
    }

    @Test
    void testSerialize_producesCIMCompliantV1_12AcknowledgementEnvelope() throws SerdeInitializationException, SerializationException {
        // Given
        var dateTime = ZonedDateTime.of(2024, 1, 1, 0, 0, 0, 0, ZoneOffset.UTC);
        var document = new energy.eddie.cim.v1_12.ack.AcknowledgementEnvelope()
                .withMessageDocumentHeader(
                        new energy.eddie.cim.v1_12.ack.MessageDocumentHeader()
                                .withCreationDateTime(dateTime)
                                .withMetaInformation(
                                        new energy.eddie.cim.v1_12.ack.MetaInformation()
                                                .withConnectionId("1")
                                                .withRequestPermissionId("pid")
                                                .withDataNeedId("dnid")
                                                .withDocumentType("acknowledgement-market-document")
                                                .withFinalCustomerId("fcid")
                                                .withDataSourceId("dsid")
                                                .withRegionConnector("aiida")
                                                .withRegionCountry("AT")
                                                .withAsset(
                                                        new energy.eddie.cim.v1_12.ack.Asset()
                                                                .withType("CONNECTION-AGREEMENT-POINT")
                                                                .withOperatorId("AT003000")
                                                                .withMeterId("003114735")
                                                )
                                )
                )
                .withMarketDocument(
                        new AcknowledgementMarketDocument()
                                .withMRID("MRID")
                                .withCreatedDateTime(dateTime)
                                .withSenderMarketParticipantMRID(
                                        new energy.eddie.cim.v1_12.ack.PartyIDString()
                                                .withCodingScheme(energy.eddie.cim.v1_12.StandardCodingSchemeTypeList.AUSTRIA_NATIONAL_CODING_SCHEME.value())
                                                .withValue("AT00300"))
                                .withSenderMarketParticipantMarketRoleType(energy.eddie.cim.v1_12.StandardRoleTypeList.FLEXIBILITY_SERVICE_PROVIDER.value())
                                .withSenderMarketParticipantMarketRoleType(energy.eddie.cim.v1_12.StandardRoleTypeList.SYSTEM_OPERATOR.value())
                                .withReceiverMarketParticipantMRID(
                                        new energy.eddie.cim.v1_12.ack.PartyIDString()
                                                .withCodingScheme(energy.eddie.cim.v1_12.StandardCodingSchemeTypeList.AUSTRIA_NATIONAL_CODING_SCHEME.value())
                                                .withValue("id")
                                )
                                .withReceiverMarketParticipantMarketRoleType(StandardRoleTypeList.CONSUMER.value())
                                .withReceivedMarketDocumentMRID("prev-id")
                                .withReceivedMarketDocumentRevisionNumber("1")
                                .withReceivedMarketDocumentProcessProcessType(energy.eddie.cim.v1_12.StandardProcessTypeList.AGREED_CAPACITY_ALLOCATION.value())
                                .withReceivedMarketDocumentCreatedDateTime(dateTime)
                                .withReasons(
                                        new Reason()
                                                .withCode(energy.eddie.cim.v1_12.StandardReasonCodeTypeList.MESSAGE_FULLY_ACCEPTED.value())
                                                .withText("asdf")
                                )
                                .withRejectedTimeSeries(
                                        new energy.eddie.cim.v1_12.ack.TimeSeries()
                                                .withMRID("MRID")
                                                .withVersion("1")
                                                .withInErrorPeriods(
                                                        new TimePeriod()
                                                                .withTimeInterval(
                                                                        new energy.eddie.cim.v1_12.ack.ESMPDateTimeInterval()
                                                                                .withStart(dateTime.toString())
                                                                                .withEnd(dateTime.toString())
                                                                )
                                                                .withReasons(
                                                                        new Reason()
                                                                                .withCode(energy.eddie.cim.v1_12.StandardReasonCodeTypeList.MESSAGE_FULLY_ACCEPTED.value())
                                                                                .withText("Invalid time series data")
                                                                )
                                                )
                                                .withReasons(
                                                        new Reason()
                                                                .withCode(energy.eddie.cim.v1_12.StandardReasonCodeTypeList.MESSAGE_FULLY_ACCEPTED.value())
                                                                .withText("Invalid time series data")
                                                )
                                )
                );
        var serde = new XmlMessageSerde();

        // When
        var res = serde.serialize(document);
        var valid = XmlValidator.validateV112AcknowledgementMarketDocument(res);
        var count = countExplicitNamespaces(res);

        // Then
        assertTrue(valid);
        assertEquals(1, count);
    }

    @SuppressWarnings({"resource", "DataFlowIssue"})
    @Test
    void testDeserializeList_forNonCimType() throws SerdeInitializationException, IOException, DeserializationException {
        // Given
        var expected = List.of(
                new ConnectionStatusMessage(
                        "1",
                        "5c945d84-8120-4f30-9c69-2dc1dbbb4a43",
                        "9bd0668f-cc19-40a8-99db-dc2cb2802b17",
                        new SimpleDataSourceInformation("DE", "sim", "sim", "sim"),
                        ZonedDateTime.parse("2026-07-13T00:00:00.000000000Z"),
                        PermissionProcessStatus.CREATED,
                        "",
                        NullNode.getInstance()
                ),
                new ConnectionStatusMessage(
                        "1",
                        "5c945d84-8120-4f30-9c69-2dc1dbbb4a43",
                        "9bd0668f-cc19-40a8-99db-dc2cb2802b17",
                        new SimpleDataSourceInformation("DE", "sim", "sim", "sim"),
                        ZonedDateTime.parse("2026-07-13T00:00:00.000000000Z"),
                        PermissionProcessStatus.VALIDATED,
                        "",
                        NullNode.getInstance()
                )
        );
        var input = XmlMessageSerdeTest.class
                .getResourceAsStream("/agnostic/connectionStatusMessageList.xml")
                .readAllBytes();
        var serde = new XmlMessageSerde();

        // When
        var res = serde.deserializeList(input, ConnectionStatusMessage.class);

        // Then
        assertEquals(expected, res);
    }

    @SuppressWarnings({"resource", "DataFlowIssue"})
    @Test
    void testDeserializeList_forCimType() throws SerdeInitializationException, IOException, DeserializationException {
        // Given
        var input = XmlMessageSerdeTest.class
                .getResourceAsStream("/cim/v0_82/permissionMarketDocumentList.xml")
                .readAllBytes();
        var serde = new XmlMessageSerde();

        // When
        var res = serde.deserializeList(input, PermissionEnvelope.class);

        // Then
        assertEquals(2, res.size());
    }

    @Test
    void testDeserialize_withMessageType_deserializesCimType() throws SerdeInitializationException, SerializationException, DeserializationException {
        // Given
        var serde = new XmlMessageSerde();
        var document = new PermissionEnvelope();
        var serialized = serde.serialize(document);

        // When
        var res = serde.deserialize(serialized, CimMessageTypes.PERMISSION_V0_82);

        // Then
        assertInstanceOf(PermissionEnvelope.class, res);
    }

    @Test
    void testDeserialize_withCustomMessageType_deserializesNonCimType() throws SerdeInitializationException, DeserializationException {
        // Given
        var serde = new XmlMessageSerde();
        var message = "<HashMap><key>value</key></HashMap>".getBytes(StandardCharsets.UTF_8);
        MessageType customType = () -> HashMap.class;

        // When
        var res = serde.deserialize(message, customType);

        // Then
        assertEquals(Map.of("key", "value"), res);
    }

    @SuppressWarnings({"resource", "DataFlowIssue"})
    @Test
    void testDeserializeList_withMessageType_deserializesCimTypes() throws SerdeInitializationException, IOException, DeserializationException {
        // Given
        var input = XmlMessageSerdeTest.class
                .getResourceAsStream("/cim/v0_82/permissionMarketDocumentList.xml")
                .readAllBytes();
        var serde = new XmlMessageSerde();

        // When
        var res = serde.deserializeList(input, CimMessageTypes.PERMISSION_V0_82);

        // Then
        assertEquals(2, res.size());
        assertInstanceOf(PermissionEnvelope.class, res.getFirst());
    }

    private static int countExplicitNamespaces(byte[] xml) {
        var xpath = new JAXPXPathEngine();
        // language=XPATH
        var countExplicitNamespaces = "count(/*/namespace::*[name() != 'xml'])";
        var count = xpath.evaluate(countExplicitNamespaces, Input.fromByteArray(xml).build());
        return Integer.parseInt(count);
    }
}