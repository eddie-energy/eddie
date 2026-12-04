// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.core;

import energy.eddie.regionconnector.at.eda.config.MeterCodeMappingConfiguration;
import energy.eddie.regionconnector.at.eda.config.MeterCodeMappingConfiguration.MeterCodeMapping;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.ConfigurationPropertySources;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;

import static energy.eddie.regionconnector.shared.cim.v1_12.QuantityTypeKind.Total_Active_Energy_Consumed_kWh;
import static energy.eddie.regionconnector.shared.cim.v1_12.QuantityTypeKind.Total_Active_Energy_Produced_kWh;
import static org.assertj.core.api.Assertions.assertThat;

class AtEdaMeterCodeMappingDefaultsTest {

    @Test
    void applicationYaml_containsExactlyTheScopedMeterCodeMappings() throws IOException {
        // Given
        var propertySources = new YamlPropertySourceLoader()
                .load("application", new ClassPathResource("application.yml"));
        var binder = new Binder(ConfigurationPropertySources.from(propertySources));

        // When
        var config = binder.bind("region-connector.at.eda", MeterCodeMappingConfiguration.class).get();

        // Then
        assertThat(config.meterCodeMapping()).containsExactlyInAnyOrder(
                new MeterCodeMapping("1-1:1.9.0 P.01", Total_Active_Energy_Consumed_kWh),
                new MeterCodeMapping("1-1:1.9.0 G.01", Total_Active_Energy_Consumed_kWh),
                new MeterCodeMapping("1-1:1.9.0 G.01T", Total_Active_Energy_Consumed_kWh),
                new MeterCodeMapping("1-1:2.9.0 P.01", Total_Active_Energy_Produced_kWh),
                new MeterCodeMapping("1-1:2.9.0 G.01", Total_Active_Energy_Produced_kWh),
                new MeterCodeMapping("1-1:2.9.0 G.01T", Total_Active_Energy_Produced_kWh),
                new MeterCodeMapping("1-1:2.9.0 G.02", Total_Active_Energy_Produced_kWh),
                new MeterCodeMapping("1-1:2.9.0 G.03", Total_Active_Energy_Produced_kWh),
                new MeterCodeMapping("1-1:2.9.0 G.03R", Total_Active_Energy_Produced_kWh),
                new MeterCodeMapping("1-1:2.9.0 P.01T", Total_Active_Energy_Produced_kWh)
        );
    }
}
