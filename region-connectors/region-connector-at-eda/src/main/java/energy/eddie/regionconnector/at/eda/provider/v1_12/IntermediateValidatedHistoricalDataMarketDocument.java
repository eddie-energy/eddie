// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.regionconnector.at.eda.provider.v1_12;

import energy.eddie.api.cim.config.CommonInformationModelConfiguration;
import energy.eddie.cim.CommonInformationModelVersions;
import energy.eddie.cim.v1_12.*;
import energy.eddie.cim.v1_12.vhd.*;
import energy.eddie.regionconnector.at.api.AtPermissionRequest;
import energy.eddie.regionconnector.at.eda.dto.*;
import energy.eddie.regionconnector.at.eda.obis.ObisCode;
import energy.eddie.regionconnector.at.eda.provider.EdaMeteringSeries;
import energy.eddie.regionconnector.shared.cim.v0_82.EsmpTimeInterval;
import energy.eddie.regionconnector.shared.cim.v1_12.vhd.VhdEnvelopeWrapper;
import energy.eddie.regionconnector.shared.cim.v1_12.vhd.VhdPoints;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.xml.datatype.DatatypeFactory;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

class IntermediateValidatedHistoricalDataMarketDocument {
    private static final Logger LOGGER = LoggerFactory.getLogger(IntermediateValidatedHistoricalDataMarketDocument.class);
    private static final String ACTIVE_ENERGY = "Active Energy";
    private static final String TOTAL = "Total";
    private final CommonInformationModelConfiguration cimConfig;
    private final EdaConsumptionRecord consumptionRecord;
    private final List<AtPermissionRequest> permissionRequests;

    IntermediateValidatedHistoricalDataMarketDocument(
            CommonInformationModelConfiguration cimConfig,
            IdentifiableConsumptionRecord consumptionRecord
    ) {
        this.cimConfig = cimConfig;
        this.consumptionRecord = consumptionRecord.consumptionRecord();
        this.permissionRequests = consumptionRecord.permissionRequests();
    }

    public List<Envelope> toVhd() {
        var sourceSeriesCount = consumptionRecord.energy()
                                                 .stream()
                                                 .mapToInt(energy -> energy.energyData().size())
                                                 .sum();
        var mappedSeries = mappedSeries();
        if (sourceSeriesCount > 0 && mappedSeries.isEmpty()) {
            LOGGER.atWarn()
                  .addArgument(consumptionRecord::messageId)
                  .log("No time series of message {} could be mapped to a quantity definition, skipping CIM v1.12 VHD");
            return List.of();
        }
        var docs = new ArrayList<Envelope>(permissionRequests.size());
        for (var permissionRequest : permissionRequests) {
            // Each envelope gets its own market document, so no state is shared between envelopes
            docs.add(new VhdEnvelopeWrapper(marketDocument(mappedSeries), permissionRequest).wrap());
        }
        return docs;
    }

    private List<MappedSeries> mappedSeries() {
        var mappedSeries = new ArrayList<MappedSeries>();
        for (var energy : consumptionRecord.energy()) {
            for (var energyData : energy.energyData()) {
                switch (classify(energyData)) {
                    case Mapped(var definition) -> mappedSeries.add(new MappedSeries(energy, energyData, definition));
                    case Excluded(var reason) -> logExclusion(energyData, reason);
                }
            }
        }
        return mappedSeries;
    }

    SeriesClassification classify(EnergyData energyData) {
        var meterCode = energyData.meterCode();
        if (meterCode == null || meterCode.isBlank()) {
            return new Excluded(ExclusionReason.MISSING_METER_CODE);
        }
        var parsed = ObisCode.parse(meterCode);
        if (parsed.isEmpty()) {
            return new Excluded(ExclusionReason.MALFORMED_METER_CODE);
        }
        var obisCode = parsed.get();
        if (obisCode.medium() != ObisCode.ELECTRICITY) {
            return new Excluded(ExclusionReason.UNSUPPORTED_MEDIUM);
        }
        var commodityFlowOccurence = commodityFlowOccurence(obisCode);
        if (commodityFlowOccurence == null) {
            return new Excluded(ExclusionReason.UNSUPPORTED_QUANTITY);
        }
        if (obisCode.measurementType() != ObisCode.ENERGY_PER_PERIOD) {
            return new Excluded(ExclusionReason.UNSUPPORTED_MEASUREMENT_TYPE);
        }
        if (obisCode.tariff() != ObisCode.TOTAL) {
            return new Excluded(ExclusionReason.UNSUPPORTED_TARIFF);
        }
        var unit = measurementUnit(energyData.billingUnit());
        if (unit.isEmpty()) {
            return new Excluded(ExclusionReason.UNKNOWN_UNIT);
        }
        return new Mapped(new QuantityDefinition()
                                  .withQuantityType(ACTIVE_ENERGY)
                                  .withCommodityFlowOccurence(commodityFlowOccurence)
                                  .withQuantityQualifier(TOTAL)
                                  .withMeasurementUnitName(unit.get()));
    }

    @Nullable
    private static CommodityDirectionKind commodityFlowOccurence(ObisCode obisCode) {
        return switch (obisCode.quantity()) {
            case ObisCode.ACTIVE_ENERGY_IMPORT -> CommodityDirectionKind.CONSUMPTION;
            case ObisCode.ACTIVE_ENERGY_EXPORT -> CommodityDirectionKind.PRODUCTION;
            default -> null;
        };
    }

    private static Optional<String> measurementUnit(@Nullable String billingUnit) {
        if (billingUnit == null) {
            return Optional.empty();
        }
        var unit = billingUnit.toUpperCase(Locale.ROOT);
        if (EdaMeteringSeries.isKnownCode(unit, code -> StandardUnitOfMeasureTypeList.fromValue(code).value())) {
            return Optional.of(unit);
        }
        return Optional.empty();
    }

    private void logExclusion(EnergyData energyData, ExclusionReason reason) {
        LOGGER.atWarn()
              .addArgument(consumptionRecord::messageId)
              .addArgument(energyData::meterCode)
              .addArgument(energyData::billingUnit)
              .addArgument(reason)
              .log("Excluding time series of message {} with meter code {} and unit {} from CIM v1.12 VHD: {}");
    }

    private VHDMarketDocument marketDocument(List<MappedSeries> mappedSeries) {
        return new VHDMarketDocument()
                .withMRID(consumptionRecord.messageId())
                .withRevisionNumber(CommonInformationModelVersions.V1_12.cimify())
                .withCreatedDateTime(consumptionRecord.documentCreationDateTime())
                .withReceiverMarketParticipantMarketRoleType(StandardRoleTypeList.CONSUMER.value())
                .withReceiverMarketParticipantMRID(
                        new PartyIDString()
                                .withCodingScheme(cimConfig.eligiblePartyNationalCodingScheme().value())
                                .withValue(consumptionRecord.receiverMessageAddress())
                )
                .withSenderMarketParticipantMarketRoleType(StandardRoleTypeList.METERING_POINT_ADMINISTRATOR.value())
                .withSenderMarketParticipantMRID(
                        new PartyIDString()
                                .withCodingScheme(StandardCodingSchemeTypeList.AUSTRIA_NATIONAL_CODING_SCHEME.value())
                                .withValue(consumptionRecord.senderMessageAddress())
                )
                .withProcessProcessType(StandardProcessTypeList.REALISED.value())
                .withTimeSeries(timeSeriesList(mappedSeries));
    }

    private List<TimeSeries> timeSeriesList(List<MappedSeries> mappedSeries) {
        var timeSeriesList = new ArrayList<TimeSeries>(mappedSeries.size());
        for (var series : mappedSeries) {
            timeSeriesList.add(timeSeries(series));
        }
        return timeSeriesList;
    }

    private TimeSeries timeSeries(MappedSeries series) {
        var energy = series.energy();
        var energyData = series.energyData();
        return new TimeSeries()
                // This defines the evolution of the timeseries, since this is going to be the first document, it's always "1"
                .withVersion("1")
                .withDateAndOrTimeDateTime(consumptionRecord.processDate())
                .withAccountingPointMRID(
                        new MeasurementPointIDString()
                                .withValue(consumptionRecord.meteringPoint())
                                .withCodingScheme(StandardCodingSchemeTypeList.AUSTRIA_NATIONAL_CODING_SCHEME.value())
                )
                .withEnergyMeasurementUnitName(series.definition().getMeasurementUnitName())
                .withEnergyQualityMeasurementUnitName(StandardUnitOfMeasureTypeList.ONE.value())
                .withReasonCode(StandardReasonCodeTypeList.ERRORS_NOT_SPECIFICALLY_IDENTIFIED.value())
                .withReasonText(energy.meteringReason())
                .withRegisteredResourceMRID(
                        new ResourceIDString()
                                .withCodingScheme(StandardCodingSchemeTypeList.AUSTRIA_NATIONAL_CODING_SCHEME.value())
                                .withValue(energyData.meterCode())
                )
                .withFlowDirectionDirection(flowDirection(series.definition().getCommodityFlowOccurence()))
                .withQuantityDefinitions(series.definition())
                .withSeriesPeriods(seriesPeriod(series));
    }

    private static String flowDirection(CommodityDirectionKind commodityFlowOccurence) {
        return switch (commodityFlowOccurence) {
            case CONSUMPTION -> StandardDirectionTypeList.DOWN.value();
            case PRODUCTION -> StandardDirectionTypeList.UP.value();
            default -> throw new IllegalStateException("Unsupported commodity flow occurence " + commodityFlowOccurence);
        };
    }

    private SeriesPeriod seriesPeriod(MappedSeries series) {
        var energy = series.energy();
        var granularity = energy.granularity();
        var duration = granularity == null ? Duration.ZERO : granularity.duration();
        var resolution = DatatypeFactory.newDefaultInstance().newDuration(duration.toMillis());
        var interval = new EsmpTimeInterval(
                energy.meterReadingStart(),
                energy.meterReadingEnd()
        );

        return new SeriesPeriod()
                .withResolution(resolution)
                .withTimeInterval(
                        new ESMPDateTimeInterval()
                                .withStart(interval.start())
                                .withEnd(interval.end())
                )
                .withPoints(points(series));
    }

    private List<Point> points(MappedSeries series) {
        List<Point> points = new ArrayList<>();
        for (var point : EdaMeteringSeries.points(series.energyData(), consumptionRecord.messageId())) {
            points.add(VhdPoints.energyPoint(point.position(), point.quantity()));
        }
        return points;
    }

    enum ExclusionReason {
        MISSING_METER_CODE,
        MALFORMED_METER_CODE,
        UNSUPPORTED_MEDIUM,
        UNSUPPORTED_QUANTITY,
        UNSUPPORTED_MEASUREMENT_TYPE,
        UNSUPPORTED_TARIFF,
        UNKNOWN_UNIT
    }

    sealed interface SeriesClassification permits Mapped, Excluded {}

    record Mapped(QuantityDefinition definition) implements SeriesClassification {}

    record Excluded(ExclusionReason reason) implements SeriesClassification {}

    private record MappedSeries(Energy energy, EnergyData energyData, QuantityDefinition definition) {}
}
