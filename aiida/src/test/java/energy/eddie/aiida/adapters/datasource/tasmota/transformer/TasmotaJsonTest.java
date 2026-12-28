// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.aiida.adapters.datasource.tasmota.transformer;

import energy.eddie.aiida.config.AiidaConfiguration;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.*;

public class TasmotaJsonTest {
    public static final String FULL_PAYLOAD = """
            {
              "Time": "2026-10-20T12:00:00",
              "ENERGY": {
                "TotalStartTime": "2026-10-01T08:00:00",
                "Total": 3.705,
                "Yesterday": 0.5,
                "Today": 0.1,
                "Period": 0,
                "Power": 45,
                "ApparentPower": 4.61,
                "ReactivePower": 6,
                "Factor": 0.98,
                "Voltage": 231,
                "Current": 0.2
              }
            }
            """;
    public static final String MINIMAL_PAYLOAD = """
            {"Time":"2026-10-20T12:00:00","ENERGY":{"Power":45,"Total":3.705}}
            """;
    public static final String NO_ENERGY_PAYLOAD = """
            {"Time":"2026-10-20T12:00:00","DS18B20":{"Id":"0000","Temperature":21.5}}
            """;
    public static final String ARRAY_PAYLOAD = """
            {"Time":"2026-10-20T12:00:00","ENERGY":{"Power":[10,20,30],"Total":[1.0,2.0,3.0]}}
            """;

    private final ObjectMapper mapper = createMapper();

    public static ObjectMapper createMapper() {
        var builder = JsonMapper.builder();
        new AiidaConfiguration().objectMapperCustomizer().customize(builder);
        return builder.build();
    }

    @Test
    void fullPayload_parsesEnergyObject_andIgnoresUnknownKeys() {
        var json = mapper.readValue(FULL_PAYLOAD, TasmotaJson.class);

        assertNotNull(json.energy());
        assertEquals(45, json.energy().get("Power"));
        assertEquals(3.705, json.energy().get("Total"));
        assertEquals(231, json.energy().get("Voltage"));
    }

    @Test
    void missingEnergy_givesNull() {
        var json = mapper.readValue(NO_ENERGY_PAYLOAD, TasmotaJson.class);

        assertNull(json.energy());
    }
}
