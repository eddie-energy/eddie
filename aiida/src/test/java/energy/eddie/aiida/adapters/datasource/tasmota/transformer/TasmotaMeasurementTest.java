// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.aiida.adapters.datasource.tasmota.transformer;

import energy.eddie.api.agnostic.aiida.ObisCode;
import energy.eddie.api.agnostic.aiida.UnitOfMeasurement;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class TasmotaMeasurementTest {
    @ParameterizedTest
    @CsvSource({
            // entry, rawValue, rawTag, obis, rawUnit, unit, value
            "POWER, 45, ENERGY:Power, POSITIVE_ACTIVE_INSTANTANEOUS_POWER, WATT, KILO_WATT, 0.045",
            "TOTAL, 3.705, ENERGY:Total, POSITIVE_ACTIVE_ENERGY, KILO_WATT_HOUR, KILO_WATT_HOUR, 3.705",
            "APPARENT_POWER, 4.61, ENERGY:ApparentPower, APPARENT_INSTANTANEOUS_POWER, VOLT_AMPERE, KILO_VOLT_AMPERE, 0.00461",
            "REACTIVE_POWER, 6, ENERGY:ReactivePower, POSITIVE_REACTIVE_INSTANTANEOUS_POWER, VOLT_AMPERE_REACTIVE, KILO_VOLT_AMPERE_REACTIVE, 0.006",
            "CURRENT, 0.2, ENERGY:Current, INSTANTANEOUS_CURRENT_IN_PHASE_L1, AMPERE, AMPERE, 0.2",
            "VOLTAGE, 231, ENERGY:Voltage, INSTANTANEOUS_VOLTAGE_IN_PHASE_L1, VOLT, VOLT, 231",
            "FACTOR, 0.98, ENERGY:Factor, INSTANTANEOUS_POWER_FACTOR, NONE, NONE, 0.98"
    })
    void constructor_setsFields(
            TasmotaEntry entry,
            String rawValue,
            String rawTag,
            ObisCode obisCode,
            UnitOfMeasurement rawUnit,
            UnitOfMeasurement unit,
            String value
    ) {
        var measurement = new TasmotaMeasurement(entry, rawValue);
        var recordValue = measurement.toAiidaRecordValue();

        assertEquals(rawTag, recordValue.rawTag());
        assertEquals(obisCode, measurement.obisCode());
        assertEquals(obisCode, recordValue.dataTag());
        assertEquals(rawUnit, recordValue.rawUnitOfMeasurement());
        assertEquals(unit, recordValue.unitOfMeasurement());
        assertEquals(rawValue, recordValue.rawValue());
        assertEquals(value, recordValue.value());
    }
}
