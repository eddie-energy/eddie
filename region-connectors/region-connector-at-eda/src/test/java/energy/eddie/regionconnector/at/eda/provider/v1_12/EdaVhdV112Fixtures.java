// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.regionconnector.at.eda.provider.v1_12;

import energy.eddie.api.agnostic.Granularity;
import energy.eddie.regionconnector.at.api.AtPermissionRequest;
import energy.eddie.regionconnector.at.eda.config.MeterCodeMappingConfiguration;
import energy.eddie.regionconnector.at.eda.config.MeterCodeMappingConfiguration.MeterCodeMapping;
import energy.eddie.regionconnector.at.eda.dto.*;
import energy.eddie.regionconnector.shared.cim.v1_12.QuantityTypeKind;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.List;

import static energy.eddie.regionconnector.at.eda.EdaRegionConnectorMetadata.AT_ZONE_ID;
import static energy.eddie.regionconnector.shared.utils.DateTimeUtils.endOfDay;

final class EdaVhdV112Fixtures {
    static final String CONSUMPTION_METER_CODE = "1-1:1.9.0 P.01";
    static final String PRODUCTION_METER_CODE = "1-1:2.9.0 P.01";

    private EdaVhdV112Fixtures() {
    }

    static MeterCodeMappingConfiguration meterCodeMapping() {
        var consumed = QuantityTypeKind.Total_Active_Energy_Consumed_kWh;
        var produced = QuantityTypeKind.Total_Active_Energy_Produced_kWh;
        return new MeterCodeMappingConfiguration(List.of(
                new MeterCodeMapping("1-1:1.9.0 P.01", consumed),
                new MeterCodeMapping("1-1:1.9.0 G.01", consumed),
                new MeterCodeMapping("1-1:1.9.0 G.01T", consumed),
                new MeterCodeMapping("1-1:2.9.0 P.01", produced),
                new MeterCodeMapping("1-1:2.9.0 G.01", produced),
                new MeterCodeMapping("1-1:2.9.0 G.01T", produced),
                new MeterCodeMapping("1-1:2.9.0 G.02", produced),
                new MeterCodeMapping("1-1:2.9.0 G.03", produced),
                new MeterCodeMapping("1-1:2.9.0 G.03R", produced),
                new MeterCodeMapping("1-1:2.9.0 P.01T", produced)
        ));
    }

    static IdentifiableConsumptionRecord consumptionRecord(List<AtPermissionRequest> permissionRequests) {
        return consumptionRecord(permissionRequests, CONSUMPTION_METER_CODE, PRODUCTION_METER_CODE);
    }

    static IdentifiableConsumptionRecord consumptionRecord(
            List<AtPermissionRequest> permissionRequests,
            String firstMeterCode,
            String secondMeterCode
    ) {
        var start = LocalDate.of(2025, 1, 1);
        var end = LocalDate.of(2025, 1, 2);
        var created = ZonedDateTime.of(2025, 1, 3, 0, 0, 0, 0, AT_ZONE_ID);
        var simpleRecord = new SimpleEdaConsumptionRecord()
                .setMessageId("messageId")
                .setConversationId("conversationId")
                .setMeteringPoint("AT0030000000000000000000000123456")
                .setStartDate(start)
                .setEndDate(end)
                .setSenderMessageAddress("eda")
                .setReceiverMessageAddress("eddie")
                .setDocumentCreationDateTime(created)
                .setEnergy(List.of(
                        new SimpleEnergy()
                                .setGranularity(Granularity.PT15M)
                                .setEnergyData(List.of(
                                        new SimpleEnergyData()
                                                .setEnergyPositions(List.of(
                                                        new EnergyPosition(BigDecimal.ONE, "L1"),
                                                        new EnergyPosition(BigDecimal.TEN, "L2"),
                                                        new EnergyPosition(BigDecimal.TWO, "unknown")
                                                ))
                                                .setMeterCode(firstMeterCode)
                                                .setBillingUnit("KWH"),
                                        new SimpleEnergyData()
                                                .setEnergyPositions(List.of(
                                                        new EnergyPosition(BigDecimal.ONE, "L3")
                                                ))
                                                .setMeterCode(secondMeterCode)
                                                .setBillingUnit("KWH")
                                ))
                                .setMeterReadingStart(start.atStartOfDay(AT_ZONE_ID))
                                .setMeterReadingEnd(endOfDay(end, AT_ZONE_ID))
                                .setMeteringReason("reason")
                ))
                .setSchemaVersion("version")
                .setProcessDate(created);
        return new IdentifiableConsumptionRecord(simpleRecord, List.copyOf(permissionRequests), start, end);
    }
}
