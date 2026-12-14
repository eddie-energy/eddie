// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.aiida.adapters.datasource.tasmota;

import energy.eddie.aiida.adapters.datasource.tasmota.transformer.TasmotaJsonTest;
import energy.eddie.aiida.config.MqttConfiguration;
import energy.eddie.aiida.models.datasource.mqtt.tasmota.TasmotaDataSource;
import energy.eddie.aiida.models.record.AiidaRecord;
import energy.eddie.aiida.models.record.AiidaRecordValue;
import energy.eddie.aiida.utils.MqttFactory;
import energy.eddie.api.agnostic.aiida.AiidaAsset;
import energy.eddie.api.agnostic.aiida.ObisCode;
import nl.altindag.log.LogCaptor;
import org.eclipse.paho.mqttv5.client.MqttAsyncClient;
import org.eclipse.paho.mqttv5.common.MqttException;
import org.eclipse.paho.mqttv5.common.MqttMessage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.MockedStatic;
import org.springframework.boot.health.contributor.Status;
import reactor.test.StepVerifier;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

public class TasmotaAdapterTest {
    private static final LogCaptor LOG_CAPTOR = LogCaptor.forClass(TasmotaAdapter.class);
    private static final String BASE = "aiida/4211ea05-d4ab-48ff-8613-8f4791a56606/tele/plug-1234ab/";
    private static final String SENSOR_TOPIC = BASE + "SENSOR";
    private static final String DATA_SOURCE_INTERNAL_HOST = "tcp://localhost:1883";
    private static final String DATA_SOURCE_TOPIC = "aiida/4211ea05-d4ab-48ff-8613-8f4791a56606/#";
    private static final TasmotaDataSource DATA_SOURCE = mock(TasmotaDataSource.class);
    private static final MqttConfiguration MQTT_CONFIGURATION = mock(MqttConfiguration.class);
    private TasmotaAdapter adapter;

    @BeforeEach
    void setUp() {
        StepVerifier.setDefaultTimeout(Duration.ofSeconds(1));

        when(DATA_SOURCE.internalHost()).thenReturn(DATA_SOURCE_INTERNAL_HOST);
        when(DATA_SOURCE.topic()).thenReturn(DATA_SOURCE_TOPIC);
        when(DATA_SOURCE.asset()).thenReturn(AiidaAsset.SUBMETER);
        when(MQTT_CONFIGURATION.password()).thenReturn("password");

        adapter = new TasmotaAdapter(DATA_SOURCE, TasmotaJsonTest.createMapper(), MQTT_CONFIGURATION);
    }

    @AfterEach
    void tearDown() {
        LOG_CAPTOR.clearLogs();
    }

    @Test
    void sensorMessage_emitsAllSevenObisValues() {
        try (MockedStatic<MqttFactory> factory = mockStatic(MqttFactory.class)) {
            mockClient(factory);

            StepVerifier.create(adapter.startFiltered(AiidaRecord.class))
                        .then(() -> adapter.messageArrived(SENSOR_TOPIC, message(TasmotaJsonTest.FULL_PAYLOAD)))
                        .expectNextMatches(aiidaRecord -> tags(aiidaRecord).equals(Set.of(
                                ObisCode.POSITIVE_ACTIVE_INSTANTANEOUS_POWER,
                                ObisCode.POSITIVE_ACTIVE_ENERGY,
                                ObisCode.APPARENT_INSTANTANEOUS_POWER,
                                ObisCode.POSITIVE_REACTIVE_INSTANTANEOUS_POWER,
                                ObisCode.INSTANTANEOUS_CURRENT_IN_PHASE_L1,
                                ObisCode.INSTANTANEOUS_VOLTAGE_IN_PHASE_L1,
                                ObisCode.INSTANTANEOUS_POWER_FACTOR)))
                        .then(adapter::close)
                        .expectComplete()
                        .verify();
        }
    }

    @Test
    void minimalPayload_emitsOnlyPowerAndEnergy() {
        try (MockedStatic<MqttFactory> factory = mockStatic(MqttFactory.class)) {
            mockClient(factory);

            StepVerifier.create(adapter.startFiltered(AiidaRecord.class))
                        .then(() -> adapter.messageArrived(SENSOR_TOPIC, message(TasmotaJsonTest.MINIMAL_PAYLOAD)))
                        .expectNextMatches(aiidaRecord -> tags(aiidaRecord).equals(Set.of(
                                ObisCode.POSITIVE_ACTIVE_INSTANTANEOUS_POWER,
                                ObisCode.POSITIVE_ACTIVE_ENERGY)))
                        .then(adapter::close)
                        .expectComplete()
                        .verify();
        }
    }

    @Test
    void scientificNotation_isParsed() {
        try (MockedStatic<MqttFactory> factory = mockStatic(MqttFactory.class)) {
            mockClient(factory);

            StepVerifier.create(adapter.startFiltered(AiidaRecord.class))
                        .then(() -> adapter.messageArrived(SENSOR_TOPIC,
                                                           message("{\"ENERGY\":{\"Power\":1.5E2}}")))
                        .expectNextMatches(aiidaRecord -> aiidaRecord.aiidaRecordValues().getFirst().value().equals("0.15"))
                        .then(adapter::close)
                        .expectComplete()
                        .verify();
        }
    }

    @Test
    void lwtMessages_emitNothing_andHealthStaysUnknown() {
        try (MockedStatic<MqttFactory> factory = mockStatic(MqttFactory.class)) {
            var client = mockClient(factory);
            when(client.isConnected()).thenReturn(true);

            StepVerifier.create(adapter.startFiltered(AiidaRecord.class))
                        .then(() -> {
                            adapter.messageArrived(BASE + "LWT", message("Online"));
                            adapter.messageArrived(BASE + "LWT", message("Offline"));
                            assertEquals(Status.UNKNOWN, adapter.health().getStatus());
                        })
                        .expectNoEvent(Duration.ofMillis(100))
                        .then(adapter::close)
                        .expectComplete()
                        .verify();
        }
    }

    static Stream<Arguments> messagesThatEmitNothing() {
        return Stream.of(
                Arguments.of(BASE + "STATE", "{\"Time\":\"2026-10-20T12:00:00\",\"UptimeSec\":100}"),
                Arguments.of(SENSOR_TOPIC, TasmotaJsonTest.NO_ENERGY_PAYLOAD),
                Arguments.of(SENSOR_TOPIC, TasmotaJsonTest.ARRAY_PAYLOAD),
                Arguments.of(SENSOR_TOPIC, "{not json")
        );
    }

    @ParameterizedTest
    @MethodSource("messagesThatEmitNothing")
    void messagesWithoutUsableEnergyValues_emitNothing(String topic, String payload) {
        try (MockedStatic<MqttFactory> factory = mockStatic(MqttFactory.class)) {
            mockClient(factory);

            StepVerifier.create(adapter.startFiltered(AiidaRecord.class))
                        .then(() -> adapter.messageArrived(topic, message(payload)))
                        .expectNoEvent(Duration.ofMillis(100))
                        .then(adapter::close)
                        .expectComplete()
                        .verify();
        }
    }

    @Test
    void malformedJson_logsError() {
        try (MockedStatic<MqttFactory> factory = mockStatic(MqttFactory.class)) {
            mockClient(factory);
            adapter.start();

            adapter.messageArrived(SENSOR_TOPIC, message("{not json"));

            assertThat(LOG_CAPTOR.getErrorLogs()).anyMatch(log -> log.contains("Error while deserializing payload"));
        }
    }

    @Test
    void givenConnectComplete_subscribesToTopic() throws MqttException {
        try (MockedStatic<MqttFactory> factory = mockStatic(MqttFactory.class)) {
            var client = mockClient(factory);

            adapter.start().subscribe();
            adapter.connectComplete(false, DATA_SOURCE_INTERNAL_HOST);

            verify(client).subscribe(DATA_SOURCE_TOPIC, 2);
        }
    }

    private static MqttAsyncClient mockClient(MockedStatic<MqttFactory> factory) {
        var client = mock(MqttAsyncClient.class);
        factory.when(() -> MqttFactory.getMqttAsyncClient(anyString(), anyString(), any())).thenReturn(client);
        return client;
    }

    private static MqttMessage message(String payload) {
        return new MqttMessage(payload.getBytes(StandardCharsets.UTF_8));
    }

    private static Set<ObisCode> tags(AiidaRecord aiidaRecord) {
        return aiidaRecord.aiidaRecordValues().stream().map(AiidaRecordValue::dataTag).collect(Collectors.toSet());
    }
}
