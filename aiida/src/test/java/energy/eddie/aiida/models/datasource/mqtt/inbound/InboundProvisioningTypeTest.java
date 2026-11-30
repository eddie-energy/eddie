// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.aiida.models.datasource.mqtt.inbound;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class InboundProvisioningTypeTest {

    @Test
    void provisioningTypes_reportTheirTransportFamily() {
        assertThat(InboundProvisioningType.REST_BEARER.isRest()).isTrue();
        assertThat(InboundProvisioningType.REST_BEARER.isMqtt()).isFalse();
        assertThat(InboundProvisioningType.REST_API_TOKEN.isRest()).isTrue();
        assertThat(InboundProvisioningType.REST_API_TOKEN.isMqtt()).isFalse();
        assertThat(InboundProvisioningType.MQTT_SERVER.isMqtt()).isTrue();
        assertThat(InboundProvisioningType.MQTT_SERVER.isRest()).isFalse();
        assertThat(InboundProvisioningType.MQTT_CLIENT.isMqtt()).isTrue();
        assertThat(InboundProvisioningType.MQTT_CLIENT.isRest()).isFalse();

        assertThat(InboundProvisioningType.NONE.isRest()).isFalse();
        assertThat(InboundProvisioningType.NONE.isMqtt()).isFalse();
    }
}
