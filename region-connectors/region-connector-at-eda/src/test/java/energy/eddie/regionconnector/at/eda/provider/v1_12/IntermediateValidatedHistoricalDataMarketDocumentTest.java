// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.regionconnector.at.eda.provider.v1_12;

import energy.eddie.api.agnostic.Granularity;
import energy.eddie.api.cim.config.PlainCommonInformationModelConfiguration;
import energy.eddie.cim.CommonInformationModelVersions;
import energy.eddie.cim.serde.SerdeInitializationException;
import energy.eddie.cim.serde.SerializationException;
import energy.eddie.cim.serde.XmlMessageSerde;
import energy.eddie.cim.testing.XmlValidator;
import energy.eddie.cim.v0_82.vhd.CodingSchemeTypeList;
import energy.eddie.cim.v1_12.StandardDirectionTypeList;
import energy.eddie.cim.v1_12.vhd.CommodityDirectionKind;
import energy.eddie.cim.v1_12.vhd.Point;
import energy.eddie.cim.v1_12.vhd.QuantityDefinition;
import energy.eddie.cim.v1_12.vhd.TimeSeries;
import energy.eddie.regionconnector.at.eda.SimplePermissionRequest;
import energy.eddie.regionconnector.at.eda.dto.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import javax.xml.datatype.DatatypeFactory;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.Arrays;
import java.util.List;

import static energy.eddie.regionconnector.at.eda.EdaRegionConnectorMetadata.AT_ZONE_ID;
import static energy.eddie.regionconnector.at.eda.provider.v1_12.EdaVhdV112Fixtures.consumptionRecord;
import static energy.eddie.regionconnector.at.eda.provider.v1_12.EdaVhdV112Fixtures.SCOPED_METER_CODES;
import static energy.eddie.regionconnector.shared.utils.DateTimeUtils.endOfDay;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.*;

class IntermediateValidatedHistoricalDataMarketDocumentTest {
    private final XmlMessageSerde serde = new XmlMessageSerde();
    private final PlainCommonInformationModelConfiguration cimConfig = new PlainCommonInformationModelConfiguration(
            CodingSchemeTypeList.AUSTRIA_NATIONAL_CODING_SCHEME,
            "epID"
    );

    IntermediateValidatedHistoricalDataMarketDocumentTest() throws SerdeInitializationException {}

    @Test
    void toVhd_mapsConsumptionRecord() {
        // Given
        var consumptionRecord = consumptionRecord(
                List.of(new SimplePermissionRequest("pid", "cid", "dnid"))
        );
        var doc = new IntermediateValidatedHistoricalDataMarketDocument(cimConfig, consumptionRecord);

        // When
        var res = doc.toVhd();

        // Then
        assertEquals(1, res.size());
        var envelope = res.getFirst();
        var meta = envelope.getMessageDocumentHeader().getMetaInformation();
        var vhd = envelope.getVHDMarketDocument();
        var consumption = vhd.getTimeSeries().getFirst();
        var production = vhd.getTimeSeries().get(1);
        assertAll(
                () -> assertEquals("pid", meta.getRequestPermissionId()),
                () -> assertEquals("AT", meta.getRegionCountry()),
                () -> assertEquals("messageId", vhd.getMRID()),
                () -> assertEquals(CommonInformationModelVersions.V1_12.cimify(), vhd.getRevisionNumber()),
                () -> assertEquals(StandardDirectionTypeList.DOWN.value(), consumption.getFlowDirectionDirection()),
                () -> assertEquals(StandardDirectionTypeList.UP.value(), production.getFlowDirectionDirection()),
                () -> assertEquals("AT0030000000000000000000000123456", consumption.getAccountingPointMRID().getValue()),
                () -> assertEquals(3, consumption.getSeriesPeriods().getFirst().getPoints().size()),
                () -> assertTrue(consumption.getSeriesPeriods().getFirst().getPoints().stream()
                                            .allMatch(point -> point.getEnergyQuantity().getQuality() == null)),
                () -> assertEquals("KWH", production.getEnergyMeasurementUnitName()),
                () -> assertThat(consumption.getQuantityDefinitions())
                        .singleElement()
                        .returns(CommodityDirectionKind.CONSUMPTION,
                                 QuantityDefinition::getCommodityFlowOccurence)
                        .returns(null, QuantityDefinition::getMRID),
                () -> assertThat(production.getQuantityDefinitions())
                        .singleElement()
                        .returns(CommodityDirectionKind.PRODUCTION,
                                 QuantityDefinition::getCommodityFlowOccurence)
                        .returns(null, QuantityDefinition::getMRID)
        );
    }

    @Test
    void toVhd_producesValidXml() throws SerializationException {
        // Given
        var consumptionRecord = consumptionRecord(
                List.of(new SimplePermissionRequest("pid", "cid", "dnid"))
        );
        var doc = new IntermediateValidatedHistoricalDataMarketDocument(cimConfig, consumptionRecord);
        // Only use the points with a known quality
        var envelope = doc.toVhd().getFirst();
        envelope.getVHDMarketDocument()
                .getTimeSeries()
                .getFirst()
                .getSeriesPeriods()
                .getFirst()
                .getPoints()
                .removeLast();

        // When
        var xml = serde.serialize(envelope);

        // Then
        assertTrue(XmlValidator.validateV112ValidatedHistoricalDataMarketDocument(xml),
                   "Failed to validate XML, see:\n" + new String(xml, StandardCharsets.UTF_8));
    }

    @Test
    void toVhd_withAllScopedMeterCodes_producesValidXml() throws SerializationException {
        // Given
        var energyData = SCOPED_METER_CODES.stream()
                                           .map(meterCode -> energyData(meterCode, "KWH", BigDecimal.ONE))
                                           .toArray(SimpleEnergyData[]::new);
        var doc = new IntermediateValidatedHistoricalDataMarketDocument(
                cimConfig,
                recordOf(energy(Granularity.PT15M, energyData))
        );

        // When
        var envelope = doc.toVhd().getFirst();
        var xml = serde.serialize(envelope);

        // Then
        var timeSeries = envelope.getVHDMarketDocument().getTimeSeries();
        assertEquals(10, timeSeries.size());
        assertTrue(timeSeries.stream().allMatch(ts -> ts.getQuantityDefinitions().size() == 1));
        assertTrue(timeSeries.stream()
                             .flatMap(ts -> ts.getSeriesPeriods().stream())
                             .flatMap(period -> period.getPoints().stream())
                             .allMatch(point -> point.getEnergyQuantity().getQuantityDefinition() == null));
        assertTrue(XmlValidator.validateV112ValidatedHistoricalDataMarketDocument(xml),
                   "Failed to validate XML, see:\n" + new String(xml, StandardCharsets.UTF_8));
    }

    @ParameterizedTest
    @CsvSource({
            "1-1:1.9.0 P.01,  consumption, A02",
            "1-1:1.9.0 G.01,  consumption, A02",
            "1-1:1.9.0 G.01T, consumption, A02",
            "1-1:2.9.0 P.01,  production,  A01",
            "1-1:2.9.0 G.01,  production,  A01",
            "1-1:2.9.0 G.01T, production,  A01",
            "1-1:2.9.0 G.02,  production,  A01",
            "1-1:2.9.0 G.03,  production,  A01",
            "1-1:2.9.0 G.03R, production,  A01",
            "1-1:2.9.0 P.01T, production,  A01",
    })
    void toVhd_builtInObisCode_populatesTimeSeriesQuantityDefinitionOnce(
            String meterCode,
            String commodityFlowOccurence,
            String direction
    ) {
        // Given
        var doc = new IntermediateValidatedHistoricalDataMarketDocument(
                cimConfig,
                recordOf(energy(Granularity.PT15M, energyData(meterCode, "KWH", BigDecimal.ONE)))
        );

        // When
        var timeSeries = onlyTimeSeries(doc);

        // Then
        var expected = new QuantityDefinition()
                .withQuantityType("Active Energy")
                .withCommodityFlowOccurence(CommodityDirectionKind.fromValue(commodityFlowOccurence))
                .withQuantityQualifier("Total")
                .withMeasurementUnitName("KWH");
        var point = timeSeries.getSeriesPeriods().getFirst().getPoints().getFirst();
        assertAll(
                () -> assertEquals(meterCode, timeSeries.getRegisteredResourceMRID().getValue()),
                () -> assertEquals(direction, timeSeries.getFlowDirectionDirection()),
                () -> assertEquals("KWH", timeSeries.getEnergyMeasurementUnitName()),
                () -> assertThat(timeSeries.getQuantityDefinitions())
                        .singleElement()
                        .usingRecursiveComparison()
                        .isEqualTo(expected),
                () -> assertNull(point.getEnergyQuantity().getQuantityDefinition()),
                () -> assertNull(point.getEnergyQualityQuantity())
        );
    }

    @Test
    void toVhd_quarterHourlyAndDailyOccurrences_selectSameQuantityDefinition() {
        // Given
        var doc = new IntermediateValidatedHistoricalDataMarketDocument(
                cimConfig,
                recordOf(
                        energy(Granularity.PT15M, energyData("1-1:2.9.0 G.01T", "KWH", BigDecimal.ONE)),
                        energy(Granularity.P1D, energyData("1-1:2.9.0 G.01T", "KWH", BigDecimal.TEN))
                )
        );

        // When
        var timeSeries = doc.toVhd().getFirst().getVHDMarketDocument().getTimeSeries();

        // Then
        var quarterHourly = timeSeries.getFirst();
        var daily = timeSeries.get(1);
        assertAll(
                () -> assertEquals(2, timeSeries.size()),
                () -> assertEquals(resolution(Granularity.PT15M), quarterHourly.getSeriesPeriods().getFirst().getResolution()),
                () -> assertEquals(resolution(Granularity.P1D), daily.getSeriesPeriods().getFirst().getResolution()),
                () -> assertThat(quarterHourly.getQuantityDefinitions())
                        .usingRecursiveFieldByFieldElementComparator()
                        .containsExactlyElementsOf(daily.getQuantityDefinitions())
        );
    }

    @Test
    void toVhd_communitySeriesSharingQuantityDefinition_remainDistinguishableAndUnchanged() {
        // Given
        var measured = new BigDecimal("1.234");
        var adjusted = new BigDecimal("0.617");
        var allocated = new BigDecimal("0.3085");
        var doc = new IntermediateValidatedHistoricalDataMarketDocument(
                cimConfig,
                recordOf(energy(
                        Granularity.PT15M,
                        energyData("1-1:2.9.0 G.01", "KWH", measured),
                        energyData("1-1:2.9.0 G.01T", "KWH", adjusted),
                        energyData("1-1:2.9.0 G.02", "KWH", allocated)
                ))
        );

        // When
        var timeSeries = doc.toVhd().getFirst().getVHDMarketDocument().getTimeSeries();

        // Then
        assertAll(
                () -> assertEquals(List.of("1-1:2.9.0 G.01", "1-1:2.9.0 G.01T", "1-1:2.9.0 G.02"),
                                   timeSeries.stream().map(ts -> ts.getRegisteredResourceMRID().getValue()).toList()),
                () -> assertEquals(List.of(measured, adjusted, allocated),
                                   timeSeries.stream().map(IntermediateValidatedHistoricalDataMarketDocumentTest::firstQuantity).toList()),
                () -> assertTrue(timeSeries.stream()
                                           .allMatch(ts -> StandardDirectionTypeList.UP.value()
                                                                                       .equals(ts.getFlowDirectionDirection())))
        );
    }

    @ParameterizedTest
    @CsvSource(nullValues = "null", value = {
            "1-1:1.4.0 P.01,  KWH",
            "1-1:2.9.0 G.01,  KVARH",
            "1-1:2.9.0 G.01,  null",
            "null,            KWH",
            "'',              KWH",
    })
    void toVhd_unmappableSeries_isExcludedWhileOtherSeriesRemain(String meterCode, String unit) {
        // Given
        var doc = new IntermediateValidatedHistoricalDataMarketDocument(
                cimConfig,
                recordOf(energy(
                        Granularity.PT15M,
                        energyData(meterCode, unit, BigDecimal.ONE),
                        energyData("1-1:1.9.0 G.01", "KWH", BigDecimal.TWO)
                ))
        );

        // When
        var timeSeries = onlyTimeSeries(doc);

        // Then
        assertAll(
                () -> assertEquals("1-1:1.9.0 G.01", timeSeries.getRegisteredResourceMRID().getValue()),
                () -> assertEquals(BigDecimal.TWO, firstQuantity(timeSeries))
        );
    }

    @ParameterizedTest
    @CsvSource(nullValues = "null", value = {
            "garbage,         KWH,   does not match OBIS code format",
            "1-1:1.9.0P.01,   KWH,   does not match OBIS code format",
            "7-1:1.9.0 G.01,  KWH,   Unsupported medium: 7",
            "1-1:3.9.0 P.01,  KWH,   Unsupported quantity: 3",
            "1-1:1.4.0 P.01,  KWH,   Unsupported measurement type: 4",
            "1-1:1.5.0 P.01,  KWT,   Unsupported measurement type: 5",
            "1-1:1.9.1 G.01,  KWH,   Unsupported tariff: 1",
            "1-1:2.9.0 G.01,  KVARH, Unknown CIM 1.12 unit: KVARH",
            "1-1:2.9.0 G.01,  M3,    Unknown CIM 1.12 unit: M3",
            "1-1:2.9.0 G.01,  null,  Missing unit",
            "null,            KWH,   Missing meter code",
            "'',              KWH,   Missing meter code",
    })
    void quantityDefinition_unmappableSeries_throwsWithReason(String meterCode, String unit, String reason) {
        // Given
        var energyData = energyData(meterCode, unit, BigDecimal.ONE);

        // When & Then
        assertThatThrownBy(() -> IntermediateValidatedHistoricalDataMarketDocument.quantityDefinition(energyData))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining(reason);
    }

    @Test
    void quantityDefinition_mappedSeries_returnsQuantityDefinition() {
        // Given
        var energyData = energyData("1-1:2.9.0 G.03R", "KWH", BigDecimal.ONE);

        // When
        var res = IntermediateValidatedHistoricalDataMarketDocument.quantityDefinition(energyData);

        // Then
        assertThat(res)
                .usingRecursiveComparison()
                .isEqualTo(new QuantityDefinition()
                                   .withQuantityType("Active Energy")
                                   .withCommodityFlowOccurence(CommodityDirectionKind.PRODUCTION)
                                   .withQuantityQualifier("Total")
                                   .withMeasurementUnitName("KWH"));
    }

    @ParameterizedTest
    @CsvSource({
            "1-1:1.9.0 G.01, KWH, Active Energy, Total,         CONSUMPTION",
            "1-1:1.8.0 P.01, KWH, Active Energy, Total,         CONSUMPTION",
            "1-1:2.8.0 P.01, KWH, Active Energy, Total,         PRODUCTION",
            "1-1:1.7.0 P.01, KWT, Active Power,  Instantaneous, CONSUMPTION",
            "1-1:2.7.0 P.01, KWT, Active Power,  Instantaneous, PRODUCTION",
            "1-1:1.6.0 P.01, KWT, Active Power,  Maximum,       CONSUMPTION",
            "1-1:2.6.0 P.01, KWT, Active Power,  Maximum,       PRODUCTION",
    })
    void quantityDefinition_measurementType_derivesQuantityTypeAndQualifier(
            String meterCode,
            String unit,
            String quantityType,
            String qualifier,
            CommodityDirectionKind commodityFlowOccurrence
    ) {
        // Given
        var energyData = energyData(meterCode, unit, BigDecimal.ONE);

        // When
        var res = IntermediateValidatedHistoricalDataMarketDocument.quantityDefinition(energyData);

        // Then
        assertThat(res)
                .usingRecursiveComparison()
                .isEqualTo(new QuantityDefinition()
                                   .withQuantityType(quantityType)
                                   .withCommodityFlowOccurence(commodityFlowOccurrence)
                                   .withQuantityQualifier(qualifier)
                                   .withMeasurementUnitName(unit));
    }

    @Test
    void quantityDefinition_meterCodeWithUnscopedSuffix_isDerivedFromObisCode() {
        // Given
        var energyData = energyData("1-1:1.9.0 X.99", "KWH", BigDecimal.ONE);

        // When
        var res = IntermediateValidatedHistoricalDataMarketDocument.quantityDefinition(energyData);

        // Then
        assertEquals(CommodityDirectionKind.CONSUMPTION, res.getCommodityFlowOccurence());
    }

    @ParameterizedTest
    @CsvSource({
            "KWH, KWH",
            "kWh, KWH",
            "kwh, KWH",
            "MWH, MWH",
            "gwh, GWH",
    })
    void toVhd_billingUnit_isUpperCasedWithoutConvertingQuantities(String billingUnit, String expectedUnit)
            throws SerializationException {
        // Given
        var quantity = new BigDecimal("1.234");
        var doc = new IntermediateValidatedHistoricalDataMarketDocument(
                cimConfig,
                recordOf(energy(Granularity.PT15M, energyData("1-1:1.9.0 G.01", billingUnit, quantity)))
        );

        // When
        var envelope = doc.toVhd().getFirst();
        var xml = serde.serialize(envelope);

        // Then
        var timeSeries = envelope.getVHDMarketDocument().getTimeSeries().getFirst();
        assertAll(
                () -> assertEquals(expectedUnit, timeSeries.getEnergyMeasurementUnitName()),
                () -> assertEquals(expectedUnit, timeSeries.getQuantityDefinitions().getFirst().getMeasurementUnitName()),
                () -> assertEquals(quantity, firstQuantity(timeSeries)),
                () -> assertTrue(XmlValidator.validateV112ValidatedHistoricalDataMarketDocument(xml),
                                 "Failed to validate XML, see:\n" + new String(xml, StandardCharsets.UTF_8))
        );
    }

    @Test
    void toVhd_withOnlyUnmappableSeries_returnsNoEnvelope() {
        // Given
        var doc = new IntermediateValidatedHistoricalDataMarketDocument(
                cimConfig,
                recordOf(energy(Granularity.PT15M, energyData("1-1:3.9.0 P.01", "KWH", BigDecimal.ONE)))
        );

        // When
        var res = doc.toVhd();

        // Then
        assertEquals(List.of(), res);
    }

    private static TimeSeries onlyTimeSeries(IntermediateValidatedHistoricalDataMarketDocument doc) {
        var timeSeries = doc.toVhd().getFirst().getVHDMarketDocument().getTimeSeries();
        assertEquals(1, timeSeries.size());
        return timeSeries.getFirst();
    }

    private static javax.xml.datatype.Duration resolution(Granularity granularity) {
        return DatatypeFactory.newDefaultInstance().newDuration(granularity.duration().toMillis());
    }

    private static BigDecimal firstQuantity(TimeSeries timeSeries) {
        Point point = timeSeries.getSeriesPeriods().getFirst().getPoints().getFirst();
        return point.getEnergyQuantity().getQuantity();
    }

    private static IdentifiableConsumptionRecord recordOf(SimpleEnergy... energies) {
        var start = LocalDate.of(2025, 1, 1);
        var end = LocalDate.of(2025, 1, 2);
        var created = ZonedDateTime.of(2025, 1, 3, 0, 0, 0, 0, AT_ZONE_ID);
        var consumptionRecord = new SimpleEdaConsumptionRecord()
                .setMessageId("messageId")
                .setConversationId("conversationId")
                .setMeteringPoint("AT0030000000000000000000000123456")
                .setStartDate(start)
                .setEndDate(end)
                .setSenderMessageAddress("eda")
                .setReceiverMessageAddress("eddie")
                .setDocumentCreationDateTime(created)
                .setEnergy(Arrays.asList(energies))
                .setSchemaVersion("version")
                .setProcessDate(created);
        return new IdentifiableConsumptionRecord(
                consumptionRecord,
                List.of(new SimplePermissionRequest("pid", "cid", "dnid")),
                start,
                end
        );
    }

    private static SimpleEnergy energy(Granularity granularity, SimpleEnergyData... energyData) {
        var start = LocalDate.of(2025, 1, 1);
        var end = LocalDate.of(2025, 1, 2);
        return new SimpleEnergy()
                .setGranularity(granularity)
                .setEnergyData(Arrays.asList(energyData))
                .setMeterReadingStart(start.atStartOfDay(AT_ZONE_ID))
                .setMeterReadingEnd(endOfDay(end, AT_ZONE_ID))
                .setMeteringReason("reason");
    }

    private static SimpleEnergyData energyData(String meterCode, String unit, BigDecimal quantity) {
        return new SimpleEnergyData()
                .setEnergyPositions(List.of(new EnergyPosition(quantity, "L1")))
                .setMeterCode(meterCode)
                .setBillingUnit(unit);
    }
}
