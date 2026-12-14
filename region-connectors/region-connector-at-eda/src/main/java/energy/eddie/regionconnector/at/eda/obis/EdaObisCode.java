// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.regionconnector.at.eda.obis;

import energy.eddie.cim.v1_12.StandardUnitOfMeasureTypeList;
import energy.eddie.cim.v1_12.vhd.CommodityDirectionKind;
import energy.eddie.cim.v1_12.vhd.QuantityDefinition;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import static energy.eddie.cim.v1_12.StandardUnitOfMeasureTypeList.KILOWATT_HOUR;
import static energy.eddie.cim.v1_12.vhd.CommodityDirectionKind.CONSUMPTION;
import static energy.eddie.cim.v1_12.vhd.CommodityDirectionKind.PRODUCTION;

public enum EdaObisCode {
    CONSUMPTION_P01("1-1:1.9.0 P.01", Labels.ACTIVE_ENERGY, CONSUMPTION, Labels.TOTAL, KILOWATT_HOUR),
    CONSUMPTION_G01("1-1:1.9.0 G.01", Labels.ACTIVE_ENERGY, CONSUMPTION, Labels.TOTAL, KILOWATT_HOUR),
    CONSUMPTION_G01T("1-1:1.9.0 G.01T", Labels.ACTIVE_ENERGY, CONSUMPTION, Labels.TOTAL, KILOWATT_HOUR),
    PRODUCTION_P01("1-1:2.9.0 P.01", Labels.ACTIVE_ENERGY, PRODUCTION, Labels.TOTAL, KILOWATT_HOUR),
    PRODUCTION_P01T("1-1:2.9.0 P.01T", Labels.ACTIVE_ENERGY, PRODUCTION, Labels.TOTAL, KILOWATT_HOUR),
    PRODUCTION_G01("1-1:2.9.0 G.01", Labels.ACTIVE_ENERGY, PRODUCTION, Labels.TOTAL, KILOWATT_HOUR),
    PRODUCTION_G01T("1-1:2.9.0 G.01T", Labels.ACTIVE_ENERGY, PRODUCTION, Labels.TOTAL, KILOWATT_HOUR),
    PRODUCTION_G02("1-1:2.9.0 G.02", Labels.ACTIVE_ENERGY, PRODUCTION, Labels.TOTAL, KILOWATT_HOUR),
    PRODUCTION_G03("1-1:2.9.0 G.03", Labels.ACTIVE_ENERGY, PRODUCTION, Labels.TOTAL, KILOWATT_HOUR),
    PRODUCTION_G03R("1-1:2.9.0 G.03R", Labels.ACTIVE_ENERGY, PRODUCTION, Labels.TOTAL, KILOWATT_HOUR);

    private static final Map<String, EdaObisCode> BY_CODE = Arrays.stream(values())
                                                                  .collect(Collectors.toUnmodifiableMap(
                                                                          obisCode -> obisCode.code,
                                                                          Function.identity()
                                                                  ));

    private final String code;
    private final String quantityType;
    private final CommodityDirectionKind commodityFlowOccurence;
    private final String quantityQualifier;
    private final StandardUnitOfMeasureTypeList measurementUnitName;

    EdaObisCode(
            String code,
            String quantityType,
            CommodityDirectionKind commodityFlowOccurence,
            String quantityQualifier,
            StandardUnitOfMeasureTypeList measurementUnitName
    ) {
        this.code = code;
        this.quantityType = quantityType;
        this.commodityFlowOccurence = commodityFlowOccurence;
        this.quantityQualifier = quantityQualifier;
        this.measurementUnitName = measurementUnitName;
    }

    public static Optional<EdaObisCode> fromCode(@Nullable String code) {
        return code == null ? Optional.empty() : Optional.ofNullable(BY_CODE.get(code));
    }

    public static QuantityDefinition quantityDefinition(
            String quantityType,
            CommodityDirectionKind commodityFlowOccurence,
            @Nullable String quantityQualifier,
            String measurementUnitName
    ) {
        return new QuantityDefinition()
                .withQuantityType(quantityType)
                .withCommodityFlowOccurence(commodityFlowOccurence)
                .withQuantityQualifier(quantityQualifier)
                .withMeasurementUnitName(measurementUnitName);
    }

    public String code() {
        return code;
    }

    public QuantityDefinition toQuantityDefinition() {
        return quantityDefinition(quantityType, commodityFlowOccurence, quantityQualifier, measurementUnitName.value());
    }

    private static final class Labels {
        static final String ACTIVE_ENERGY = "Active Energy";
        static final String TOTAL = "Total";

        private Labels() {
        }
    }
}
