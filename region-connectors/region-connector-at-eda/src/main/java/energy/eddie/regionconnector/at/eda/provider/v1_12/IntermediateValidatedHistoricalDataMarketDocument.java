// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.regionconnector.at.eda.provider.v1_12;

import energy.eddie.api.agnostic.Granularity;
import energy.eddie.api.cim.config.CommonInformationModelConfiguration;
import energy.eddie.cim.CommonInformationModelVersions;
import energy.eddie.cim.v1_12.*;
import energy.eddie.cim.v1_12.vhd.*;
import energy.eddie.regionconnector.at.api.AtPermissionRequest;
import energy.eddie.regionconnector.at.eda.dto.*;
import energy.eddie.regionconnector.at.eda.provider.EdaMeteringSeries;
import energy.eddie.regionconnector.shared.cim.v0_82.EsmpTimeInterval;
import energy.eddie.regionconnector.shared.cim.v1_12.vhd.VhdEnvelopeWrapper;
import energy.eddie.regionconnector.shared.cim.v1_12.vhd.VhdPoints;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.xml.datatype.DatatypeFactory;
import java.time.Duration;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

class IntermediateValidatedHistoricalDataMarketDocument {
    private static final Logger LOGGER = LoggerFactory.getLogger(IntermediateValidatedHistoricalDataMarketDocument.class);
    private static final String ACTIVE_ENERGY = "Active Energy";
    private static final String ACTIVE_POWER = "Active Power";
    private static final String TOTAL = "Total";
    private static final String INSTANTANEOUS = "Instantaneous";
    private static final String MAXIMUM = "Maximum";
    private static final Pattern OBIS_CODE = Pattern.compile(
            "^(?<medium>\\d{1,3})-(?<channel>\\d{1,3}):(?<quantity>\\d{1,3})\\.(?<measurement>\\d{1,3})\\.(?<tariff>\\d{1,3})(?: \\S+)?$"
    );
    private static final int ELECTRICITY = 1;
    private static final int ACTIVE_ENERGY_IMPORT = 1;
    private static final int ACTIVE_ENERGY_EXPORT = 2;
    private static final int MAXIMUM_VALUE = 6;
    private static final int INSTANTANEOUS_VALUE = 7;
    private static final int TIME_INTEGRAL = 8;
    private static final int ENERGY_PER_PERIOD = 9;
    private static final int ALL_TARIFFS = 0;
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
                try {
                    mappedSeries.add(new MappedSeries(
                            energy.meteringReason(),
                            energy.granularity(),
                            energy.meterReadingStart(),
                            energy.meterReadingEnd(),
                            energyData,
                            quantityDefinition(energyData)
                    ));
                } catch (IllegalArgumentException e) {
                    LOGGER.atWarn()
                          .addArgument(consumptionRecord::messageId)
                          .addArgument(energyData::meterCode)
                          .addArgument(energyData::billingUnit)
                          .addArgument(e::getMessage)
                          .log("Excluding time series of message {} with meter code {} and unit {} from CIM v1.12 VHD: {}");
                }
            }
        }
        return mappedSeries;
    }

    static QuantityDefinition quantityDefinition(EnergyData energyData) {
        var meterCode = energyData.meterCode();
        if (meterCode == null || meterCode.isBlank()) {
            throw new IllegalArgumentException("Missing meter code");
        }
        return quantityDefinition(meterCode).withMeasurementUnitName(measurementUnit(energyData.billingUnit()));
    }

    private static QuantityDefinition quantityDefinition(String meterCode) {
        var matcher = OBIS_CODE.matcher(meterCode);
        if (!matcher.matches()) {
            throw new IllegalArgumentException("Meter code %s does not match OBIS code format A-B:C.D.E".formatted(meterCode));
        }
        var medium = Integer.parseInt(matcher.group("medium"));
        if (medium != ELECTRICITY) {
            throw new IllegalArgumentException("Unsupported medium: " + medium);
        }
        var commodityFlowOccurrence = commodityFlowOccurrence(Integer.parseInt(matcher.group("quantity")));
        var definition = measurementType(Integer.parseInt(matcher.group("measurement")));
        var tariff = Integer.parseInt(matcher.group("tariff"));
        if (tariff != ALL_TARIFFS) {
            throw new IllegalArgumentException("Unsupported tariff: " + tariff);
        }
        return definition.withCommodityFlowOccurence(commodityFlowOccurrence);
    }

    private static QuantityDefinition measurementType(int measurement) {
        return switch (measurement) {
            case TIME_INTEGRAL, ENERGY_PER_PERIOD -> new QuantityDefinition()
                    .withQuantityType(ACTIVE_ENERGY)
                    .withQuantityQualifier(TOTAL);
            case INSTANTANEOUS_VALUE -> new QuantityDefinition()
                    .withQuantityType(ACTIVE_POWER)
                    .withQuantityQualifier(INSTANTANEOUS);
            case MAXIMUM_VALUE -> new QuantityDefinition()
                    .withQuantityType(ACTIVE_POWER)
                    .withQuantityQualifier(MAXIMUM);
            default -> throw new IllegalArgumentException("Unsupported measurement type: " + measurement);
        };
    }

    private static CommodityDirectionKind commodityFlowOccurrence(int quantity) {
        return switch (quantity) {
            case ACTIVE_ENERGY_IMPORT -> CommodityDirectionKind.CONSUMPTION;
            case ACTIVE_ENERGY_EXPORT -> CommodityDirectionKind.PRODUCTION;
            default -> throw new IllegalArgumentException("Unsupported quantity: " + quantity);
        };
    }

    private static String measurementUnit(@Nullable String billingUnit) {
        if (billingUnit == null) {
            throw new IllegalArgumentException("Missing unit");
        }
        var unit = billingUnit.toUpperCase(Locale.ROOT);
        if (!EdaMeteringSeries.isKnownCode(unit, code -> StandardUnitOfMeasureTypeList.fromValue(code).value())) {
            throw new IllegalArgumentException("Unknown CIM 1.12 unit: " + unit);
        }
        return unit;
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
                .withReasonText(series.meteringReason())
                .withRegisteredResourceMRID(
                        new ResourceIDString()
                                .withCodingScheme(StandardCodingSchemeTypeList.AUSTRIA_NATIONAL_CODING_SCHEME.value())
                                .withValue(energyData.meterCode())
                )
                .withFlowDirectionDirection(flowDirection(series.definition().getCommodityFlowOccurence()))
                .withQuantityDefinitions(series.definition())
                .withSeriesPeriods(seriesPeriod(series));
    }

    private static String flowDirection(CommodityDirectionKind commodityFlowOccurrence) {
        return switch (commodityFlowOccurrence) {
            case CONSUMPTION -> StandardDirectionTypeList.DOWN.value();
            case PRODUCTION -> StandardDirectionTypeList.UP.value();
            default -> throw new IllegalStateException("Unsupported commodity flow occurrence " + commodityFlowOccurrence);
        };
    }

    private SeriesPeriod seriesPeriod(MappedSeries series) {
        var granularity = series.granularity();
        var duration = granularity == null ? Duration.ZERO : granularity.duration();
        var resolution = DatatypeFactory.newDefaultInstance().newDuration(duration.toMillis());
        var interval = new EsmpTimeInterval(series.meterReadingStart(), series.meterReadingEnd());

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

    private record MappedSeries(
            String meteringReason,
            @Nullable Granularity granularity,
            ZonedDateTime meterReadingStart,
            ZonedDateTime meterReadingEnd,
            EnergyData energyData,
            QuantityDefinition definition
    ) {}
}
