// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.regionconnector.at.eda.obis;

import energy.eddie.cim.v1_12.StandardUnitOfMeasureTypeList;
import energy.eddie.cim.v1_12.vhd.QuantityDefinition;
import org.jspecify.annotations.Nullable;

public record ObisQuantityDefinition(
        String quantityType,
        CommodityFlowOccurence commodityFlowOccurence,
        @Nullable String quantityQualifier,
        StandardUnitOfMeasureTypeList measurementUnitName
) {
    public ObisQuantityDefinition(EdaObisCode obisCode) {
        this(
                obisCode.quantityType(),
                obisCode.commodityFlowOccurence(),
                obisCode.quantityQualifier(),
                obisCode.measurementUnitName()
        );
    }

    public boolean acceptsUnit(@Nullable String unit) {
        return measurementUnitName.value().equals(unit);
    }

    public QuantityDefinition toCim() {
        return new QuantityDefinition()
                .withQuantityType(quantityType)
                .withCommodityFlowOccurence(commodityFlowOccurence.commodityDirectionKind())
                .withQuantityQualifier(quantityQualifier)
                .withMeasurementUnitName(measurementUnitName.value());
    }
}
