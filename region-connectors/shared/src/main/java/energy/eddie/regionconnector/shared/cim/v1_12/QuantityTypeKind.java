// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.regionconnector.shared.cim.v1_12;

import energy.eddie.cim.v1_12.StandardDirectionTypeList;
import energy.eddie.cim.v1_12.StandardUnitOfMeasureTypeList;
import energy.eddie.cim.v1_12.vhd.CommodityDirectionKind;
import jakarta.annotation.Nullable;

import java.math.BigDecimal;

import static energy.eddie.cim.v1_12.StandardUnitOfMeasureTypeList.*;
import static energy.eddie.regionconnector.shared.cim.v1_12.QuantityTypeKind.CommodityFlow.CONSUMPTION;
import static energy.eddie.regionconnector.shared.cim.v1_12.QuantityTypeKind.CommodityFlow.PRODUCTION;
import static energy.eddie.regionconnector.shared.cim.v1_12.QuantityTypeKind.UnitConversion.NONE;
import static energy.eddie.regionconnector.shared.cim.v1_12.QuantityTypeKind.UnitConversion.VOLT_TO_KILOVOLT;

@SuppressWarnings("java:S115")
public enum QuantityTypeKind {
    Total_Active_Energy_Consumed_kWh("Active Energy", CONSUMPTION, "Total", KILOWATT_HOUR, NONE),
    Total_Active_Energy_Produced_kWh("Active Energy", PRODUCTION, "Total", KILOWATT_HOUR, NONE),
    Instantaneous_Active_Power_Consumption_kW("Active Power", CONSUMPTION, "Instantaneous", KILOWATT, NONE),
    Instantaneous_Active_Power_Generation_kW("Active Power", PRODUCTION, "Instantaneous", KILOWATT, NONE),
    Instantaneous_Voltage_V_in_phase_L1("Voltage", null, "Instantaneous L1", KILOVOLT, VOLT_TO_KILOVOLT),
    Instantaneous_Voltage_V_in_phase_L2("Voltage", null, "Instantaneous L2", KILOVOLT, VOLT_TO_KILOVOLT),
    Instantaneous_Voltage_V_in_phase_L3("Voltage", null, "Instantaneous L3", KILOVOLT, VOLT_TO_KILOVOLT),
    Instantaneous_Current_A_in_phase_L1("Current", null, "Instantaneous L1", AMPERE, NONE),
    Instantaneous_Current_A_in_phase_L2("Current", null, "Instantaneous L2", AMPERE, NONE),
    Instantaneous_Current_A_in_phase_L3("Current", null, "Instantaneous L3", AMPERE, NONE),
    Instantaneous_PowerFactor("Power Factor", null, "Instantaneous", ONE, NONE),
    Total_Active_Energy_Consumed_kWh_in_phase_L1("Active Energy", CONSUMPTION, "Total L1", KILOWATT_HOUR, NONE),
    Total_Active_Energy_Consumed_kWh_in_phase_L2("Active Energy", CONSUMPTION, "Total L2", KILOWATT_HOUR, NONE),
    Total_Active_Energy_Consumed_kWh_in_phase_L3("Active Energy", CONSUMPTION, "Total L3", KILOWATT_HOUR, NONE),
    Total_Active_Energy_Produced_kWh_in_phase_L1("Active Energy", PRODUCTION, "Total L1", KILOWATT_HOUR, NONE),
    Total_Active_Energy_Produced_kWh_in_phase_L2("Active Energy", PRODUCTION, "Total L2", KILOWATT_HOUR, NONE),
    Total_Active_Energy_Produced_kWh_in_phase_L3("Active Energy", PRODUCTION, "Total L3", KILOWATT_HOUR, NONE),
    Instantaneous_Active_Power_Consumption_kW_in_phase_L1("Active Power", CONSUMPTION, "Instantaneous L1", KILOWATT, NONE),
    Instantaneous_Active_Power_Consumption_kW_in_phase_L2("Active Power", CONSUMPTION, "Instantaneous L2", KILOWATT, NONE),
    Instantaneous_Active_Power_Consumption_kW_in_phase_L3("Active Power", CONSUMPTION, "Instantaneous L3", KILOWATT, NONE),
    Instantaneous_Reactive_Power_Consumption_kvar("Reactive Power", CONSUMPTION, "Instantaneous", KILOVOLT_AMPERE_REACTIVE, NONE),
    Instantaneous_Reactive_Power_Consumption_kvar_in_phase_L1("Reactive Power", CONSUMPTION, "Instantaneous L1", KILOVOLT_AMPERE_REACTIVE, NONE),
    Instantaneous_Reactive_Power_Consumption_kvar_in_phase_L2("Reactive Power", CONSUMPTION, "Instantaneous L2", KILOVOLT_AMPERE_REACTIVE, NONE),
    Instantaneous_Reactive_Power_Consumption_kvar_in_phase_L3("Reactive Power", CONSUMPTION, "Instantaneous L3", KILOVOLT_AMPERE_REACTIVE, NONE),
    Instantaneous_Reactive_Power_Generation_kvar("Reactive Power", PRODUCTION, "Instantaneous", KILOVOLT_AMPERE_REACTIVE, NONE),
    Instantaneous_Voltage_V("Voltage", null, "Instantaneous", KILOVOLT, VOLT_TO_KILOVOLT),
    Instantaneous_Current_A("Current", null, "Instantaneous", AMPERE, NONE),
    Instantaneous_Current_A_in_phase_neutral("Current", null, "Instantaneous neutral", AMPERE, NONE),
    Maximum_Current_A("Current", null, "Maximum", AMPERE, NONE),
    Maximum_Current_A_in_phase_L1("Current", null, "Maximum L1", AMPERE, NONE),
    Maximum_Current_A_in_phase_L2("Current", null, "Maximum L2", AMPERE, NONE),
    Maximum_Current_A_in_phase_L3("Current", null, "Maximum L3", AMPERE, NONE),
    Instantaneous_Power_Factor_in_phase_L1("Power Factor", null, "Instantaneous L1", ONE, NONE),
    Instantaneous_Power_Factor_in_phase_L2("Power Factor", null, "Instantaneous L2", ONE, NONE),
    Instantaneous_Power_Factor_in_phase_L3("Power Factor", null, "Instantaneous L3", ONE, NONE),
    Frequency_Hz("Frequency", null, null, HERTZ, NONE);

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
}
