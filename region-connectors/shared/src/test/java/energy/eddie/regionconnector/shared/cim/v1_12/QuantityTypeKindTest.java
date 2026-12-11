// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.regionconnector.shared.cim.v1_12;

import energy.eddie.cim.v1_12.StandardDirectionTypeList;
import energy.eddie.cim.v1_12.vhd.CommodityDirectionKind;
import energy.eddie.cim.v1_12.vhd.QuantityDefinition;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

class QuantityTypeKindTest {

    @ParameterizedTest
    @CsvSource(nullValues = "omitted", textBlock = """
            Total_Active_Energy_Consumed_kWh,                          Active Energy,  consumption, Total,                 KWH
            Total_Active_Energy_Produced_kWh,                          Active Energy,  production,  Total,                 KWH
            Instantaneous_Active_Power_Consumption_kW,                 Active Power,   consumption, Instantaneous,         KWT
            Instantaneous_Active_Power_Generation_kW,                  Active Power,   production,  Instantaneous,         KWT
            Instantaneous_Voltage_V_in_phase_L1,                       Voltage,        omitted,     Instantaneous L1,      KVT
            Instantaneous_Voltage_V_in_phase_L2,                       Voltage,        omitted,     Instantaneous L2,      KVT
            Instantaneous_Voltage_V_in_phase_L3,                       Voltage,        omitted,     Instantaneous L3,      KVT
            Instantaneous_Current_A_in_phase_L1,                       Current,        omitted,     Instantaneous L1,      AMP
            Instantaneous_Current_A_in_phase_L2,                       Current,        omitted,     Instantaneous L2,      AMP
            Instantaneous_Current_A_in_phase_L3,                       Current,        omitted,     Instantaneous L3,      AMP
            Instantaneous_PowerFactor,                                 Power Factor,   omitted,     Instantaneous,         C62
            Total_Active_Energy_Consumed_kWh_in_phase_L1,              Active Energy,  consumption, Total L1,              KWH
            Total_Active_Energy_Consumed_kWh_in_phase_L2,              Active Energy,  consumption, Total L2,              KWH
            Total_Active_Energy_Consumed_kWh_in_phase_L3,              Active Energy,  consumption, Total L3,              KWH
            Total_Active_Energy_Produced_kWh_in_phase_L1,              Active Energy,  production,  Total L1,              KWH
            Total_Active_Energy_Produced_kWh_in_phase_L2,              Active Energy,  production,  Total L2,              KWH
            Total_Active_Energy_Produced_kWh_in_phase_L3,              Active Energy,  production,  Total L3,              KWH
            Instantaneous_Active_Power_Consumption_kW_in_phase_L1,     Active Power,   consumption, Instantaneous L1,      KWT
            Instantaneous_Active_Power_Consumption_kW_in_phase_L2,     Active Power,   consumption, Instantaneous L2,      KWT
            Instantaneous_Active_Power_Consumption_kW_in_phase_L3,     Active Power,   consumption, Instantaneous L3,      KWT
            Instantaneous_Reactive_Power_Consumption_kvar,             Reactive Power, consumption, Instantaneous,         KVR
            Instantaneous_Reactive_Power_Consumption_kvar_in_phase_L1, Reactive Power, consumption, Instantaneous L1,      KVR
            Instantaneous_Reactive_Power_Consumption_kvar_in_phase_L2, Reactive Power, consumption, Instantaneous L2,      KVR
            Instantaneous_Reactive_Power_Consumption_kvar_in_phase_L3, Reactive Power, consumption, Instantaneous L3,      KVR
            Instantaneous_Reactive_Power_Generation_kvar,              Reactive Power, production,  Instantaneous,         KVR
            Instantaneous_Voltage_V,                                   Voltage,        omitted,     Instantaneous,         KVT
            Instantaneous_Current_A,                                   Current,        omitted,     Instantaneous,         AMP
            Instantaneous_Current_A_in_phase_neutral,                  Current,        omitted,     Instantaneous neutral, AMP
            Maximum_Current_A,                                         Current,        omitted,     Maximum,               AMP
            Maximum_Current_A_in_phase_L1,                             Current,        omitted,     Maximum L1,            AMP
            Maximum_Current_A_in_phase_L2,                             Current,        omitted,     Maximum L2,            AMP
            Maximum_Current_A_in_phase_L3,                             Current,        omitted,     Maximum L3,            AMP
            Instantaneous_Power_Factor_in_phase_L1,                    Power Factor,   omitted,     Instantaneous L1,      C62
            Instantaneous_Power_Factor_in_phase_L2,                    Power Factor,   omitted,     Instantaneous L2,      C62
            Instantaneous_Power_Factor_in_phase_L3,                    Power Factor,   omitted,     Instantaneous L3,      C62
            Frequency_Hz,                                              Frequency,      omitted,     omitted,               HTZ
            """)
    void member_carriesReviewedAttributes(
            QuantityTypeKind kind,
            String quantityType,
            String commodityFlowOccurence,
            String quantityQualifier,
            String unit
    ) {
        assertThat(kind.quantityType()).isEqualTo(quantityType);
        assertThat(kind.commodityFlowOccurence() == null ? null : kind.commodityFlowOccurence().value())
                .isEqualTo(commodityFlowOccurence);
        assertThat(kind.quantityQualifier()).isEqualTo(quantityQualifier);
        assertThat(kind.unit().value()).isEqualTo(unit);
    }

    @Test
    void memberNames_matchGeneratedCimQuantityTypeKind() {
        var handwritten = Arrays.stream(QuantityTypeKind.values())
                                .map(kind -> kind.name().toUpperCase(Locale.ROOT))
                                .toList();
        var generated = Arrays.stream(energy.eddie.cim.v1_12.rtd.QuantityTypeKind.values())
                              .map(Enum::name)
                              .toList();

        assertThat(handwritten).containsExactlyInAnyOrderElementsOf(generated);
    }

    @ParameterizedTest
    @CsvSource({
            "CONSUMPTION, DOWN, CONSUMPTION",
            "PRODUCTION,  UP,   PRODUCTION",
    })
    void commodityFlow_mapsToCimDirections(
            QuantityTypeKind.CommodityFlow flow,
            StandardDirectionTypeList flowDirection,
            CommodityDirectionKind commodityDirectionKind
    ) {
        assertThat(flow.flowDirection()).isEqualTo(flowDirection);
        assertThat(flow.commodityDirectionKind()).isEqualTo(commodityDirectionKind);
        assertThat(flow.commodityDirectionKind().value()).isEqualTo(flow.value());
    }

    @ParameterizedTest
    @EnumSource(value = QuantityTypeKind.class, names = "Instantaneous_Voltage_V.*", mode = EnumSource.Mode.MATCH_ALL)
    void voltageMember_acceptsVoltOnly(QuantityTypeKind kind) {
        assertThat(kind.sourceUnit()).isEqualTo("V");
        assertThat(kind.acceptsSourceUnit("V")).isTrue();
        assertThat(kind.acceptsSourceUnit("KVT")).isFalse();
    }

    @ParameterizedTest
    @EnumSource(value = QuantityTypeKind.class, names = "Instantaneous_Voltage_V.*", mode = EnumSource.Mode.MATCH_NONE)
    void nonVoltageMember_acceptsItsCimUnitOnly(QuantityTypeKind kind) {
        assertThat(kind.acceptsSourceUnit(kind.unit().value())).isTrue();
        assertThat(kind.acceptsSourceUnit("MWH")).isFalse();
        assertThat(kind.acceptsSourceUnit(null)).isFalse();
    }

    @ParameterizedTest
    @EnumSource(value = QuantityTypeKind.class, names = "Instantaneous_Voltage_V.*", mode = EnumSource.Mode.MATCH_ALL)
    void voltageMember_convertsVoltToKilovolt(QuantityTypeKind kind) {
        var res = kind.toCimQuantity(new BigDecimal("230"));

        assertThat(res).isEqualByComparingTo("0.230");
        assertThat(kind.conversion()).isEqualTo(QuantityTypeKind.UnitConversion.VOLT_TO_KILOVOLT);
    }

    @ParameterizedTest
    @EnumSource(value = QuantityTypeKind.class, names = "Instantaneous_Voltage_V.*", mode = EnumSource.Mode.MATCH_NONE)
    void nonVoltageMember_keepsQuantityUnchanged(QuantityTypeKind kind) {
        var quantity = new BigDecimal("12.345");

        var res = kind.toCimQuantity(quantity);

        assertThat(res).isEqualTo(quantity);
        assertThat(kind.conversion()).isEqualTo(QuantityTypeKind.UnitConversion.NONE);
    }

    @ParameterizedTest
    @CsvSource({
            "Total_Active_Energy_Consumed_kWh, CONSUMPTION",
            "Total_Active_Energy_Produced_kWh, PRODUCTION",
    })
    void toQuantityDefinition_describesMemberOnce(QuantityTypeKind kind, CommodityDirectionKind commodityFlowOccurence) {
        var expected = new QuantityDefinition()
                .withMRID(kind.name())
                .withQuantityType("Active Energy")
                .withCommodityFlowOccurence(commodityFlowOccurence)
                .withQuantityQualifier("Total")
                .withMeasurementUnitName("KWH");

        var res = kind.toQuantityDefinition();

        assertThat(res).usingRecursiveComparison().isEqualTo(expected);
    }

    @ParameterizedTest
    @EnumSource(QuantityTypeKind.class)
    void toQuantityDefinition_usesNameAsMridAndCimUnit(QuantityTypeKind kind) {
        var res = kind.toQuantityDefinition();

        assertThat(res.getMRID()).isEqualTo(kind.name());
        assertThat(res.getMeasurementUnitName()).isEqualTo(kind.unit().value());
    }

    @Test
    void toQuantityDefinition_withoutCommodityFlow_omitsFlowAndQualifier() {
        var res = QuantityTypeKind.Frequency_Hz.toQuantityDefinition();

        assertThat(res.getCommodityFlowOccurence()).isNull();
        assertThat(res.getQuantityQualifier()).isNull();
        assertThat(res.getQuantityType()).isEqualTo("Frequency");
    }
}
