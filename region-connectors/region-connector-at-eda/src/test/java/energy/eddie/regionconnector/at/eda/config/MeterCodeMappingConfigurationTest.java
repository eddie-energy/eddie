// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.regionconnector.at.eda.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.context.properties.bind.validation.BindValidationException;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.MapPropertySource;

import java.util.Map;

import static energy.eddie.regionconnector.shared.cim.v1_12.QuantityTypeKind.Instantaneous_Active_Power_Consumption_kW;
import static energy.eddie.regionconnector.shared.cim.v1_12.QuantityTypeKind.Total_Active_Energy_Produced_kWh;
import static org.assertj.core.api.Assertions.assertThat;

class MeterCodeMappingConfigurationTest {
    private static final String PREFIX = "region-connector.at.eda.meter-code-mapping";

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(EnableConfig.class)
            .withPropertyValues(
                    PREFIX + "[0].meter-code=1-1:2.9.0 G.01T",
                    PREFIX + "[0].quantity-type-kind=Total_Active_Energy_Produced_kWh"
            );

    @Test
    void configuredMapping_resolvesCompleteMeterCode() {
        contextRunner.run(context -> {
            assertThat(context).hasNotFailed();
            var config = context.getBean(MeterCodeMappingConfiguration.class);
            assertThat(config.quantityTypeKindFor("1-1:2.9.0 G.01T")).contains(Total_Active_Energy_Produced_kWh);
            assertThat(config.quantityTypeKindFor("1-1:2.9.0 G.01")).isEmpty();
            assertThat(config.quantityTypeKindFor(null)).isEmpty();
        });
    }

    @Test
    void additionalMeterCode_isSupportedThroughConfigurationOnly() {
        contextRunner
                .withPropertyValues(
                        PREFIX + "[1].meter-code=1-1:1.7.0 P.01",
                        PREFIX + "[1].quantity-type-kind=Instantaneous_Active_Power_Consumption_kW"
                )
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context.getBean(MeterCodeMappingConfiguration.class).quantityTypeKindFor("1-1:1.7.0 P.01"))
                            .contains(Instantaneous_Active_Power_Consumption_kW);
                });
    }

    @Test
    void duplicateMeterCode_failsStartup() {
        contextRunner
                .withPropertyValues(
                        PREFIX + "[1].meter-code=1-1:2.9.0 G.01T",
                        PREFIX + "[1].quantity-type-kind=Total_Active_Energy_Consumed_kWh"
                )
                .run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(context.getStartupFailure())
                            .rootCause()
                            .hasMessageContaining("Duplicate meter code '1-1:2.9.0 G.01T'");
                });
    }

    @Test
    void unknownQuantityTypeKind_failsStartup() {
        contextRunner
                .withPropertyValues(PREFIX + "[0].quantity-type-kind=Total_Active_Energy_Generic")
                .run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(context.getStartupFailure())
                            .rootCause()
                            .hasMessageContaining("Total_Active_Energy_Generic");
                });
    }

    @ParameterizedTest
    @ValueSource(strings = {"Instantaneous_Voltage_V", "Instantaneous_Current_A", "Instantaneous_PowerFactor", "Frequency_Hz"})
    void quantityTypeKindWithoutCommodityFlow_failsStartup(String quantityTypeKind) {
        contextRunner
                .withPropertyValues(PREFIX + "[0].quantity-type-kind=" + quantityTypeKind)
                .run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(context.getStartupFailure())
                            .rootCause()
                            .hasMessageContaining("has no commodity flow");
                });
    }

    @ParameterizedTest
    @ValueSource(strings = {" ", "1-1:2.9.0 G.01T ", " 1-1:2.9.0 G.01T", "1-1:2.9.0 G.01T-toolong-xyz"})
    void invalidMeterCode_failsStartup(String meterCode) {
        new ApplicationContextRunner()
                .withUserConfiguration(EnableConfig.class)
                .withPropertyValues(PREFIX + "[0].quantity-type-kind=Total_Active_Energy_Produced_kWh")
                .withInitializer(context -> context.getEnvironment()
                                                   .getPropertySources()
                                                   .addFirst(new MapPropertySource(
                                                           "meterCode",
                                                           Map.of(PREFIX + "[0].meter-code", meterCode)
                                                   )))
                .run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(context.getStartupFailure())
                            .rootCause()
                            .isInstanceOf(BindValidationException.class)
                            .hasMessageContaining("meterCodeMapping[0].meterCode");
                });
    }

    @Test
    void missingQuantityTypeKind_failsStartup() {
        new ApplicationContextRunner()
                .withUserConfiguration(EnableConfig.class)
                .withPropertyValues(PREFIX + "[0].meter-code=1-1:2.9.0 G.01T")
                .run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(context.getStartupFailure())
                            .rootCause()
                            .isInstanceOf(BindValidationException.class)
                            .hasMessageContaining("meterCodeMapping[0].quantityTypeKind");
                });
    }

    @Test
    void missingMapping_failsStartup() {
        new ApplicationContextRunner()
                .withUserConfiguration(EnableConfig.class)
                .run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(context.getStartupFailure())
                            .rootCause()
                            .isInstanceOf(BindValidationException.class)
                            .hasMessageContaining("meterCodeMapping");
                });
    }

    @Configuration
    @EnableConfigurationProperties(MeterCodeMappingConfiguration.class)
    static class EnableConfig {}
}
