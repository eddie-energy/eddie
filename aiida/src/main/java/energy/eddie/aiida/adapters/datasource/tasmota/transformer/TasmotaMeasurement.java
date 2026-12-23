// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.aiida.adapters.datasource.tasmota.transformer;

import energy.eddie.aiida.adapters.datasource.SmartMeterAdapterMeasurement;
import energy.eddie.api.agnostic.aiida.ObisCode;
import energy.eddie.api.agnostic.aiida.UnitOfMeasurement;

public class TasmotaMeasurement extends SmartMeterAdapterMeasurement {
    private static final String SENSOR_KEY_PREFIX = "ENERGY:";
    private final TasmotaEntry entry;

    public TasmotaMeasurement(TasmotaEntry entry, String rawValue) {
        super(SENSOR_KEY_PREFIX + entry.key(), rawValue);
        this.entry = entry;
    }

    @Override
    public ObisCode obisCode() {
        return entry.obisCode();
    }

    @Override
    public UnitOfMeasurement rawUnitOfMeasurement() {
        return entry.rawUnitOfMeasurement();
    }
}
