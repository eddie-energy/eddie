// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.aiida.adapters.datasource.tasmota.transformer;

import energy.eddie.api.agnostic.aiida.ObisCode;
import energy.eddie.api.agnostic.aiida.UnitOfMeasurement;

public enum TasmotaEntry {
    POWER("Power", ObisCode.POSITIVE_ACTIVE_INSTANTANEOUS_POWER, UnitOfMeasurement.WATT),
    TOTAL("Total", ObisCode.POSITIVE_ACTIVE_ENERGY, UnitOfMeasurement.KILO_WATT_HOUR),
    APPARENT_POWER("ApparentPower", ObisCode.APPARENT_INSTANTANEOUS_POWER, UnitOfMeasurement.VOLT_AMPERE),
    REACTIVE_POWER(
            "ReactivePower",
            ObisCode.POSITIVE_REACTIVE_INSTANTANEOUS_POWER,
            UnitOfMeasurement.VOLT_AMPERE_REACTIVE
    ),
    CURRENT("Current", ObisCode.INSTANTANEOUS_CURRENT_IN_PHASE_L1, UnitOfMeasurement.AMPERE),
    VOLTAGE("Voltage", ObisCode.INSTANTANEOUS_VOLTAGE_IN_PHASE_L1, UnitOfMeasurement.VOLT),
    FACTOR("Factor", ObisCode.INSTANTANEOUS_POWER_FACTOR, UnitOfMeasurement.NONE);

    private final String key;
    private final ObisCode obisCode;
    private final UnitOfMeasurement rawUnitOfMeasurement;

    TasmotaEntry(String key, ObisCode obisCode, UnitOfMeasurement rawUnitOfMeasurement) {
        this.key = key;
        this.obisCode = obisCode;
        this.rawUnitOfMeasurement = rawUnitOfMeasurement;
    }

    public String key() {
        return key;
    }

    public ObisCode obisCode() {
        return obisCode;
    }

    public UnitOfMeasurement rawUnitOfMeasurement() {
        return rawUnitOfMeasurement;
    }
}
