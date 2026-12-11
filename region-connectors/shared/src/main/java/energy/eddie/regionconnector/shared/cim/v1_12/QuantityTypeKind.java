// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.regionconnector.shared.cim.v1_12;

import energy.eddie.cim.v1_12.StandardDirectionTypeList;
import energy.eddie.cim.v1_12.StandardUnitOfMeasureTypeList;
import energy.eddie.cim.v1_12.vhd.CommodityDirectionKind;
import energy.eddie.cim.v1_12.vhd.QuantityDefinition;
import jakarta.annotation.Nullable;

import java.math.BigDecimal;

import static energy.eddie.cim.v1_12.StandardUnitOfMeasureTypeList.*;
import static energy.eddie.regionconnector.shared.cim.v1_12.QuantityTypeKind.CommodityFlow.CONSUMPTION;
import static energy.eddie.regionconnector.shared.cim.v1_12.QuantityTypeKind.CommodityFlow.PRODUCTION;
import static energy.eddie.regionconnector.shared.cim.v1_12.QuantityTypeKind.UnitConversion.NONE;
import static energy.eddie.regionconnector.shared.cim.v1_12.QuantityTypeKind.UnitConversion.VOLT_TO_KILOVOLT;

@SuppressWarnings("java:S115")
public enum QuantityTypeKind {
    Total_Active_Energy_Consumed_kWh(Labels.ACTIVE_ENERGY, CONSUMPTION, Labels.TOTAL, KILOWATT_HOUR, NONE),
    Total_Active_Energy_Produced_kWh(Labels.ACTIVE_ENERGY, PRODUCTION, Labels.TOTAL, KILOWATT_HOUR, NONE),
    Instantaneous_Active_Power_Consumption_kW(Labels.ACTIVE_POWER, CONSUMPTION, Labels.INSTANTANEOUS, KILOWATT, NONE),
    Instantaneous_Active_Power_Generation_kW(Labels.ACTIVE_POWER, PRODUCTION, Labels.INSTANTANEOUS, KILOWATT, NONE),
    Instantaneous_Voltage_V_in_phase_L1(Labels.VOLTAGE, null, Labels.INSTANTANEOUS_L1, KILOVOLT, VOLT_TO_KILOVOLT),
    Instantaneous_Voltage_V_in_phase_L2(Labels.VOLTAGE, null, Labels.INSTANTANEOUS_L2, KILOVOLT, VOLT_TO_KILOVOLT),
    Instantaneous_Voltage_V_in_phase_L3(Labels.VOLTAGE, null, Labels.INSTANTANEOUS_L3, KILOVOLT, VOLT_TO_KILOVOLT),
    Instantaneous_Current_A_in_phase_L1(Labels.CURRENT, null, Labels.INSTANTANEOUS_L1, AMPERE, NONE),
    Instantaneous_Current_A_in_phase_L2(Labels.CURRENT, null, Labels.INSTANTANEOUS_L2, AMPERE, NONE),
    Instantaneous_Current_A_in_phase_L3(Labels.CURRENT, null, Labels.INSTANTANEOUS_L3, AMPERE, NONE),
    Instantaneous_PowerFactor(Labels.POWER_FACTOR, null, Labels.INSTANTANEOUS, ONE, NONE),
    Total_Active_Energy_Consumed_kWh_in_phase_L1(Labels.ACTIVE_ENERGY, CONSUMPTION, Labels.TOTAL_L1, KILOWATT_HOUR, NONE),
    Total_Active_Energy_Consumed_kWh_in_phase_L2(Labels.ACTIVE_ENERGY, CONSUMPTION, Labels.TOTAL_L2, KILOWATT_HOUR, NONE),
    Total_Active_Energy_Consumed_kWh_in_phase_L3(Labels.ACTIVE_ENERGY, CONSUMPTION, Labels.TOTAL_L3, KILOWATT_HOUR, NONE),
    Total_Active_Energy_Produced_kWh_in_phase_L1(Labels.ACTIVE_ENERGY, PRODUCTION, Labels.TOTAL_L1, KILOWATT_HOUR, NONE),
    Total_Active_Energy_Produced_kWh_in_phase_L2(Labels.ACTIVE_ENERGY, PRODUCTION, Labels.TOTAL_L2, KILOWATT_HOUR, NONE),
    Total_Active_Energy_Produced_kWh_in_phase_L3(Labels.ACTIVE_ENERGY, PRODUCTION, Labels.TOTAL_L3, KILOWATT_HOUR, NONE),
    Instantaneous_Active_Power_Consumption_kW_in_phase_L1(Labels.ACTIVE_POWER, CONSUMPTION, Labels.INSTANTANEOUS_L1, KILOWATT, NONE),
    Instantaneous_Active_Power_Consumption_kW_in_phase_L2(Labels.ACTIVE_POWER, CONSUMPTION, Labels.INSTANTANEOUS_L2, KILOWATT, NONE),
    Instantaneous_Active_Power_Consumption_kW_in_phase_L3(Labels.ACTIVE_POWER, CONSUMPTION, Labels.INSTANTANEOUS_L3, KILOWATT, NONE),
    Instantaneous_Reactive_Power_Consumption_kvar(Labels.REACTIVE_POWER, CONSUMPTION, Labels.INSTANTANEOUS, KILOVOLT_AMPERE_REACTIVE, NONE),
    Instantaneous_Reactive_Power_Consumption_kvar_in_phase_L1(Labels.REACTIVE_POWER, CONSUMPTION, Labels.INSTANTANEOUS_L1, KILOVOLT_AMPERE_REACTIVE, NONE),
    Instantaneous_Reactive_Power_Consumption_kvar_in_phase_L2(Labels.REACTIVE_POWER, CONSUMPTION, Labels.INSTANTANEOUS_L2, KILOVOLT_AMPERE_REACTIVE, NONE),
    Instantaneous_Reactive_Power_Consumption_kvar_in_phase_L3(Labels.REACTIVE_POWER, CONSUMPTION, Labels.INSTANTANEOUS_L3, KILOVOLT_AMPERE_REACTIVE, NONE),
    Instantaneous_Reactive_Power_Generation_kvar(Labels.REACTIVE_POWER, PRODUCTION, Labels.INSTANTANEOUS, KILOVOLT_AMPERE_REACTIVE, NONE),
    Instantaneous_Voltage_V(Labels.VOLTAGE, null, Labels.INSTANTANEOUS, KILOVOLT, VOLT_TO_KILOVOLT),
    Instantaneous_Current_A(Labels.CURRENT, null, Labels.INSTANTANEOUS, AMPERE, NONE),
    Instantaneous_Current_A_in_phase_neutral(Labels.CURRENT, null, Labels.INSTANTANEOUS_NEUTRAL, AMPERE, NONE),
    Maximum_Current_A(Labels.CURRENT, null, Labels.MAXIMUM, AMPERE, NONE),
    Maximum_Current_A_in_phase_L1(Labels.CURRENT, null, Labels.MAXIMUM_L1, AMPERE, NONE),
    Maximum_Current_A_in_phase_L2(Labels.CURRENT, null, Labels.MAXIMUM_L2, AMPERE, NONE),
    Maximum_Current_A_in_phase_L3(Labels.CURRENT, null, Labels.MAXIMUM_L3, AMPERE, NONE),
    Instantaneous_Power_Factor_in_phase_L1(Labels.POWER_FACTOR, null, Labels.INSTANTANEOUS_L1, ONE, NONE),
    Instantaneous_Power_Factor_in_phase_L2(Labels.POWER_FACTOR, null, Labels.INSTANTANEOUS_L2, ONE, NONE),
    Instantaneous_Power_Factor_in_phase_L3(Labels.POWER_FACTOR, null, Labels.INSTANTANEOUS_L3, ONE, NONE),
    Frequency_Hz(Labels.FREQUENCY, null, null, HERTZ, NONE);

    private final String quantityType;
    @Nullable
    private final CommodityFlow commodityFlowOccurence;
    @Nullable
    private final String quantityQualifier;
    private final StandardUnitOfMeasureTypeList unit;
    private final UnitConversion conversion;

    QuantityTypeKind(
            String quantityType,
            @Nullable CommodityFlow commodityFlowOccurence,
            @Nullable String quantityQualifier,
            StandardUnitOfMeasureTypeList unit,
            UnitConversion conversion
    ) {
        this.quantityType = quantityType;
        this.commodityFlowOccurence = commodityFlowOccurence;
        this.quantityQualifier = quantityQualifier;
        this.unit = unit;
        this.conversion = conversion;
    }

    public String quantityType() {
        return quantityType;
    }

    @Nullable
    public CommodityFlow commodityFlowOccurence() {
        return commodityFlowOccurence;
    }

    @Nullable
    public String quantityQualifier() {
        return quantityQualifier;
    }

    public StandardUnitOfMeasureTypeList unit() {
        return unit;
    }

    public UnitConversion conversion() {
        return conversion;
    }

    public String sourceUnit() {
        return conversion.sourceUnit(unit);
    }

    public boolean acceptsSourceUnit(@Nullable String sourceUnit) {
        return sourceUnit().equals(sourceUnit);
    }

    public BigDecimal toCimQuantity(BigDecimal sourceQuantity) {
        return conversion.apply(sourceQuantity);
    }

    public QuantityDefinition toQuantityDefinition() {
        return new QuantityDefinition()
                .withMRID(name())
                .withQuantityType(quantityType)
                .withCommodityFlowOccurence(commodityFlowOccurence == null ? null : commodityFlowOccurence.commodityDirectionKind())
                .withQuantityQualifier(quantityQualifier)
                .withMeasurementUnitName(unit.value());
    }

    public enum CommodityFlow {
        CONSUMPTION("consumption", StandardDirectionTypeList.DOWN, CommodityDirectionKind.CONSUMPTION),
        PRODUCTION("production", StandardDirectionTypeList.UP, CommodityDirectionKind.PRODUCTION);

        private final String value;
        private final StandardDirectionTypeList flowDirection;
        private final CommodityDirectionKind commodityDirectionKind;

        CommodityFlow(String value, StandardDirectionTypeList flowDirection, CommodityDirectionKind commodityDirectionKind) {
            this.value = value;
            this.flowDirection = flowDirection;
            this.commodityDirectionKind = commodityDirectionKind;
        }

        public String value() {
            return value;
        }

        public StandardDirectionTypeList flowDirection() {
            return flowDirection;
        }

        public CommodityDirectionKind commodityDirectionKind() {
            return commodityDirectionKind;
        }
    }

    public enum UnitConversion {
        NONE {
            @Override
            String sourceUnit(StandardUnitOfMeasureTypeList cimUnit) {
                return cimUnit.value();
            }

            @Override
            BigDecimal apply(BigDecimal quantity) {
                return quantity;
            }
        },
        VOLT_TO_KILOVOLT {
            @Override
            String sourceUnit(StandardUnitOfMeasureTypeList cimUnit) {
                return "V";
            }

            @Override
            BigDecimal apply(BigDecimal quantity) {
                return quantity.movePointLeft(3);
            }
        };

        abstract String sourceUnit(StandardUnitOfMeasureTypeList cimUnit);

        abstract BigDecimal apply(BigDecimal quantity);
    }

    private static final class Labels {
        static final String ACTIVE_ENERGY = "Active Energy";
        static final String ACTIVE_POWER = "Active Power";
        static final String REACTIVE_POWER = "Reactive Power";
        static final String VOLTAGE = "Voltage";
        static final String CURRENT = "Current";
        static final String POWER_FACTOR = "Power Factor";
        static final String FREQUENCY = "Frequency";
        static final String TOTAL = "Total";
        static final String TOTAL_L1 = "Total L1";
        static final String TOTAL_L2 = "Total L2";
        static final String TOTAL_L3 = "Total L3";
        static final String INSTANTANEOUS = "Instantaneous";
        static final String INSTANTANEOUS_L1 = "Instantaneous L1";
        static final String INSTANTANEOUS_L2 = "Instantaneous L2";
        static final String INSTANTANEOUS_L3 = "Instantaneous L3";
        static final String INSTANTANEOUS_NEUTRAL = "Instantaneous neutral";
        static final String MAXIMUM = "Maximum";
        static final String MAXIMUM_L1 = "Maximum L1";
        static final String MAXIMUM_L2 = "Maximum L2";
        static final String MAXIMUM_L3 = "Maximum L3";

        private Labels() {
        }
    }
}
