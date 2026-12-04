// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.regionconnector.at.eda.provider.v1_12;

import energy.eddie.api.cim.config.CommonInformationModelConfiguration;
import energy.eddie.cim.CommonInformationModelVersions;
import energy.eddie.cim.v1_12.*;
import energy.eddie.cim.v1_12.vhd.*;
import energy.eddie.regionconnector.at.api.AtPermissionRequest;
import energy.eddie.regionconnector.at.eda.config.MeterCodeMappingConfiguration;
import energy.eddie.regionconnector.at.eda.dto.*;
import energy.eddie.regionconnector.at.eda.provider.EdaMeteringSeries;
import energy.eddie.regionconnector.shared.cim.v0_82.EsmpTimeInterval;
import energy.eddie.regionconnector.shared.cim.v1_12.QuantityTypeKind;
import energy.eddie.regionconnector.shared.cim.v1_12.vhd.VhdEnvelopeWrapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.xml.datatype.DatatypeFactory;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

class IntermediateValidatedHistoricalDataMarketDocument {
    private static final Logger LOGGER = LoggerFactory.getLogger(IntermediateValidatedHistoricalDataMarketDocument.class);
    private final CommonInformationModelConfiguration cimConfig;
    private final MeterCodeMappingConfiguration meterCodeMapping;
    private final EdaConsumptionRecord consumptionRecord;
    private final List<AtPermissionRequest> permissionRequests;

    IntermediateValidatedHistoricalDataMarketDocument(
            CommonInformationModelConfiguration cimConfig,
            MeterCodeMappingConfiguration meterCodeMapping,
            IdentifiableConsumptionRecord consumptionRecord
    ) {
        this.cimConfig = cimConfig;
        this.meterCodeMapping = meterCodeMapping;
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
                  .log("No time series of message {} could be mapped to a quantity type kind, skipping CIM v1.12 VHD");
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
                map(energyData).ifPresent(kind -> mappedSeries.add(new MappedSeries(energy, energyData, kind)));
            }
        }
        return mappedSeries;
    }

    private Optional<QuantityTypeKind> map(EnergyData energyData) {
        var meterCode = energyData.meterCode();
        if (meterCode == null || meterCode.isBlank()) {
            return excluded(energyData, ExclusionReason.MISSING_METER_CODE);
        }
        var kind = meterCodeMapping.quantityTypeKindFor(meterCode);
        if (kind.isEmpty()) {
            return excluded(energyData, ExclusionReason.UNMAPPED_METER_CODE);
        }
        var quantityTypeKind = kind.get();
        if (quantityTypeKind.conversion() != QuantityTypeKind.UnitConversion.NONE
            || !quantityTypeKind.unit().value().equals(energyData.billingUnit())) {
            return excluded(energyData, ExclusionReason.UNIT_MISMATCH);
        }
        if (quantityTypeKind.commodityFlowOccurence() == null) {
            return excluded(energyData, ExclusionReason.NO_COMMODITY_DIRECTION);
        }
        return kind;
    }

    private Optional<QuantityTypeKind> excluded(EnergyData energyData, ExclusionReason reason) {
        LOGGER.atWarn()
              .addArgument(consumptionRecord::messageId)
              .addArgument(energyData::meterCode)
              .addArgument(energyData::billingUnit)
              .addArgument(reason)
              .log("Excluding time series of message {} with meter code {} and unit {} from CIM v1.12 VHD: {}");
        return Optional.empty();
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
            timeSeriesList.add(timeSeries(series.energy(), series.energyData(), series.kind()));
        }
        return timeSeriesList;
    }

    private TimeSeries timeSeries(Energy energy, EnergyData energyData, QuantityTypeKind kind) {
        return new TimeSeries()
                // This defines the evolution of the timeseries, since this is going to be the first document, it's always "1"
                .withVersion("1")
                .withDateAndOrTimeDateTime(consumptionRecord.processDate())
                .withAccountingPointMRID(
                        new MeasurementPointIDString()
                                .withValue(consumptionRecord.meteringPoint())
                                .withCodingScheme(StandardCodingSchemeTypeList.AUSTRIA_NATIONAL_CODING_SCHEME.value())
                )
                .withEnergyMeasurementUnitName(kind.unit().value())
                .withEnergyQualityMeasurementUnitName(StandardUnitOfMeasureTypeList.ONE.value())
                .withReasonCode(StandardReasonCodeTypeList.ERRORS_NOT_SPECIFICALLY_IDENTIFIED.value())
                .withReasonText(energy.meteringReason())
                .withRegisteredResourceMRID(
                        new ResourceIDString()
                                .withCodingScheme(StandardCodingSchemeTypeList.AUSTRIA_NATIONAL_CODING_SCHEME.value())
                                .withValue(energyData.meterCode())
                )
                .withFlowDirectionDirection(flowDirection(kind))
                .withSeriesPeriods(seriesPeriod(energy, energyData, kind));
    }

    private SeriesPeriod seriesPeriod(Energy energy, EnergyData energyData, QuantityTypeKind kind) {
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
                .withPoints(points(energyData, kind));
    }

    private static String flowDirection(QuantityTypeKind kind) {
        var flow = kind.commodityFlowOccurence();
        if (flow == null) {
            throw new IllegalStateException("Quantity type kind " + kind + " has no commodity flow");
        }
        return switch (flow) {
            case CONSUMPTION -> StandardDirectionTypeList.DOWN.value();
            case PRODUCTION -> StandardDirectionTypeList.UP.value();
        };
    }

    private List<Point> points(EnergyData energyData, QuantityTypeKind kind) {
        var flow = kind.commodityFlowOccurence();
        var commodityFlowOccurence = flow == null ? null : CommodityDirectionKind.fromValue(flow.value());
        List<Point> points = new ArrayList<>();
        for (var point : EdaMeteringSeries.points(energyData, consumptionRecord.messageId())) {
            points.add(new Point()
                               .withPosition(point.position())
                               .withEnergyQuantityQuantity(kind.toCimQuantity(point.quantity()))
                               .withEnergyQuantityQuality(point.quality())
                               .withEnergyQuantityQuantityDefinitionQuantityType(kind.quantityType())
                               .withEnergyQuantityQuantityDefinitionCommodityFlowOccurence(commodityFlowOccurence)
                               .withEnergyQuantityQuantityDefinitionQuantityQualifier(kind.quantityQualifier())
                               .withEnergyQuantityQuantityDefinitionMeasurementUnitName(kind.unit().value()));
        }
        return points;
    }

    enum ExclusionReason {
        MISSING_METER_CODE,
        UNMAPPED_METER_CODE,
        UNIT_MISMATCH,
        NO_COMMODITY_DIRECTION
    }

    private record MappedSeries(Energy energy, EnergyData energyData, QuantityTypeKind kind) {}
}
