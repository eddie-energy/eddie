// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.regionconnector.at.eda.obis;

import energy.eddie.cim.v1_12.StandardDirectionTypeList;
import energy.eddie.cim.v1_12.StandardUnitOfMeasureTypeList;
import energy.eddie.cim.v1_12.vhd.CommodityDirectionKind;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class ObisQuantityDefinitionTest {

    @Test
    void constructor_fromObisCode_takesItsValues() {
        // When
        var definition = new ObisQuantityDefinition(EdaObisCode.CONSUMPTION_G01T);

        // Then
        assertThat(definition).isEqualTo(new ObisQuantityDefinition(
                "Active Energy",
                CommodityFlowOccurence.CONSUMPTION,
                "Total",
                StandardUnitOfMeasureTypeList.KILOWATT_HOUR
        ));
    }

    @Test
    void toCim_writesAllFieldsWithoutMRID() {
        // Given
        var definition = new ObisQuantityDefinition(EdaObisCode.PRODUCTION_G02);

        // When
        var cim = definition.toCim();

        // Then
        assertThat(cim.getMRID()).isNull();
        assertThat(cim.getQuantityType()).isEqualTo("Active Energy");
        assertThat(cim.getCommodityFlowOccurence()).isEqualTo(CommodityDirectionKind.PRODUCTION);
        assertThat(cim.getQuantityQualifier()).isEqualTo("Total");
        assertThat(cim.getMeasurementUnitName()).isEqualTo("KWH");
    }

    @Test
    void toCim_withoutQuantityQualifier_omitsIt() {
        // Given
        var definition = new ObisQuantityDefinition(
                "Active Energy",
                CommodityFlowOccurence.PRODUCTION,
                null,
                StandardUnitOfMeasureTypeList.KILOWATT_HOUR
        );

        // When
        var cim = definition.toCim();

        // Then
        assertThat(cim.getQuantityQualifier()).isNull();
    }

    @Test
    void commodityFlowOccurence_definesFlowDirection() {
        assertThat(CommodityFlowOccurence.CONSUMPTION.flowDirection()).isEqualTo(StandardDirectionTypeList.DOWN);
        assertThat(CommodityFlowOccurence.PRODUCTION.flowDirection()).isEqualTo(StandardDirectionTypeList.UP);
    }

    @Test
    void acceptsUnit_matchingUnit_returnsTrue() {
        assertThat(new ObisQuantityDefinition(EdaObisCode.CONSUMPTION_P01).acceptsUnit("KWH")).isTrue();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"kWh", "MWH", "KW"})
    void acceptsUnit_otherUnit_returnsFalse(String unit) {
        assertThat(new ObisQuantityDefinition(EdaObisCode.CONSUMPTION_P01).acceptsUnit(unit)).isFalse();
    }
}
