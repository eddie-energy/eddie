// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.aiida.adapters.datasource.tasmota;

import energy.eddie.aiida.adapters.datasource.MqttDataSourceAdapter;
import energy.eddie.aiida.adapters.datasource.SmartMeterAdapterMeasurement;
import energy.eddie.aiida.adapters.datasource.tasmota.transformer.TasmotaEntry;
import energy.eddie.aiida.adapters.datasource.tasmota.transformer.TasmotaJson;
import energy.eddie.aiida.adapters.datasource.tasmota.transformer.TasmotaMeasurement;
import energy.eddie.aiida.config.MqttConfiguration;
import energy.eddie.aiida.models.datasource.mqtt.tasmota.TasmotaDataSource;
import energy.eddie.aiida.models.record.AiidaRecord;
import org.eclipse.paho.mqttv5.common.MqttMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Data source adapter for Tasmota devices with energy monitoring, such as the Nous A1T. It reads the {@code ENERGY}
 * object of the telemetry messages published on {@code <FullTopic>/tele/<topic>/SENSOR}.
 * The timestamp of an emitted record is the time the message arrived at AIIDA;
 * the {@code Time} field of the device is ignored.
 */
public class TasmotaAdapter extends MqttDataSourceAdapter<TasmotaDataSource> {
    private static final Logger LOGGER = LoggerFactory.getLogger(TasmotaAdapter.class);
    private static final String SENSOR_TOPIC_SUFFIX = "/SENSOR";
    private final ObjectMapper mapper;

    /**
     * Creates the data source for Tasmota devices. It connects to the specified MQTT broker and expects that the
     * device publishes its telemetry below the topic of the data source.
     *
     * @param dataSource        The entity of the data source.
     * @param mapper            {@link ObjectMapper} that is used to deserialize the JSON messages.
     * @param mqttConfiguration The MQTT configuration that is used to connect to the MQTT broker.
     */
    public TasmotaAdapter(TasmotaDataSource dataSource, ObjectMapper mapper, MqttConfiguration mqttConfiguration) {
        super(dataSource, LOGGER, mqttConfiguration);
        this.mapper = mapper;
    }

    /**
     * MQTT callback function that is called when a new message from the broker is received. Will convert the message to
     * an {@link AiidaRecord} and publish it on the Flux returned by {@link #start()}.
     *
     * @param topic   Name of the topic, the message was published to.
     * @param message The actual message.
     */
    @Override
    public void messageArrived(String topic, MqttMessage message) {
        if (!topic.endsWith(SENSOR_TOPIC_SUFFIX)) {
            LOGGER.trace("Ignoring non-telemetry topic {}", topic);
            return;
        }

        var payload = new String(message.getPayload(), StandardCharsets.UTF_8).trim();
        try {
            var energy = mapper.readValue(payload, TasmotaJson.class).energy();
            if (energy == null) {
                LOGGER.trace("SENSOR message without ENERGY: {}", payload);
                return;
            }

            var aiidaRecordValues = Stream.of(TasmotaEntry.values())
                                          .flatMap(entry -> measurementOf(entry, energy))
                                          .map(SmartMeterAdapterMeasurement::toAiidaRecordValue)
                                          .toList();

            if (!aiidaRecordValues.isEmpty()) {
                emitAiidaRecord(aiidaRecordValues);
            }
        } catch (JacksonException e) {
            LOGGER.error("Error while deserializing payload received from adapter. Payload was {}", payload, e);
        }
    }

    private static Stream<TasmotaMeasurement> measurementOf(TasmotaEntry entry, Map<String, Object> energy) {
        return energy.get(entry.key()) instanceof Number number
                ? Stream.of(new TasmotaMeasurement(entry, String.valueOf(number)))
                : Stream.empty();
    }
}
