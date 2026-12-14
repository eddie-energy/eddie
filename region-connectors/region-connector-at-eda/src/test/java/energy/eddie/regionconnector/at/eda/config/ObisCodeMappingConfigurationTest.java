// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.regionconnector.at.eda.config;

import energy.eddie.cim.v1_12.vhd.CommodityDirectionKind;
import energy.eddie.cim.v1_12.vhd.QuantityDefinition;
import energy.eddie.regionconnector.at.eda.obis.EdaObisCode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.context.properties.bind.validation.BindValidationException;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.MapPropertySource;

import java.util.Map;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class ObisCodeMappingConfigurationTest {
    private static final String PREFIX = "region-connector.at.eda.obis-code-mapping";

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(EnableConfig.class)
            .withPropertyValues(
                    PREFIX + "[0].obis-code=1-1:1.8.0 G.04",
                    PREFIX + "[0].quantity-type=Active Energy",
                    PREFIX + "[0].commodity-flow-occurence=consumption",
                    PREFIX + "[0].quantity-qualifier=Tariff 1",
                    PREFIX + "[0].measurement-unit-name=KWH"
            );

    @Test
    void withoutConfiguration_resolvesOnlyBuiltInObisCodes() {
        new ApplicationContextRunner()
                .withUserConfiguration(EnableConfig.class)
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    var config = context.getBean(ObisCodeMappingConfiguration.class);
                    assertThat(config.obisCodeMapping()).isEmpty();
                    assertThat(config.quantityDefinitionFor("1-1:2.9.0 G.01T"))
                            .hasValueSatisfying(definition -> assertThat(definition)
                                    .usingRecursiveComparison()
                                    .isEqualTo(EdaObisCode.PRODUCTION_G01T.toQuantityDefinition()));
                    assertThat(config.quantityDefinitionFor("1-1:1.8.0 G.04")).isEmpty();
                    assertThat(config.quantityDefinitionFor(null)).isEmpty();
                });
    }

    @Test
    void configuredObisCode_resolvesConfiguredQuantityDefinition() {
        contextRunner.run(context -> {
            assertThat(context).hasNotFailed();
            var config = context.getBean(ObisCodeMappingConfiguration.class);
            var expected = new QuantityDefinition()
                    .withQuantityType("Active Energy")
                    .withCommodityFlowOccurence(CommodityDirectionKind.CONSUMPTION)
                    .withQuantityQualifier("Tariff 1")
                    .withMeasurementUnitName("KWH");
            assertThat(config.quantityDefinitionFor("1-1:1.8.0 G.04"))
                    .hasValueSatisfying(definition -> assertThat(definition)
                            .usingRecursiveComparison()
                            .isEqualTo(expected));
            assertThat(config.quantityDefinitionFor("1-1:1.9.0 P.01"))
                    .hasValueSatisfying(definition -> assertThat(definition)
                            .usingRecursiveComparison()
                            .isEqualTo(EdaObisCode.CONSUMPTION_P01.toQuantityDefinition()));
        });
    }

    @Test
    void configuredObisCode_withoutQuantityQualifier_isAccepted() {
        new ApplicationContextRunner()
                .withUserConfiguration(EnableConfig.class)
                .withPropertyValues(
                        PREFIX + "[0].obis-code=1-1:2.8.0 G.04",
                        PREFIX + "[0].quantity-type=Active Energy",
                        PREFIX + "[0].commodity-flow-occurence=production",
                        PREFIX + "[0].measurement-unit-name=KWH"
                )
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context.getBean(ObisCodeMappingConfiguration.class).quantityDefinitionFor("1-1:2.8.0 G.04"))
                            .hasValueSatisfying(definition -> {
                                assertThat(definition.getCommodityFlowOccurence()).isEqualTo(CommodityDirectionKind.PRODUCTION);
                                assertThat(definition.getQuantityQualifier()).isNull();
                            });
                });
    }

    @Test
    void builtInObisCode_failsStartup() {
        contextRunner
                .withPropertyValues(PREFIX + "[0].obis-code=1-1:1.9.0 G.01")
                .run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(context.getStartupFailure())
                            .rootCause()
                            .hasMessageContaining("OBIS code '1-1:1.9.0 G.01'")
                            .hasMessageContaining("is already mapped by EDDIE");
                });
    }

    @Test
    void duplicateObisCode_failsStartup() {
        contextRunner
                .withPropertyValues(
                        PREFIX + "[1].obis-code=1-1:1.8.0 G.04",
                        PREFIX + "[1].quantity-type=Active Energy",
                        PREFIX + "[1].commodity-flow-occurence=production",
                        PREFIX + "[1].measurement-unit-name=KWH"
                )
                .run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(context.getStartupFailure())
                            .rootCause()
                            .hasMessageContaining("Duplicate OBIS code '1-1:1.8.0 G.04'");
                });
    }

    @ParameterizedTest
    @ValueSource(strings = {"consumptionIncrease", "productionDecrease", "export"})
    void unsupportedCommodityFlowOccurence_failsStartup(String commodityFlowOccurence) {
        contextRunner
                .withPropertyValues(PREFIX + "[0].commodity-flow-occurence=" + commodityFlowOccurence)
                .run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(context.getStartupFailure())
                            .rootCause()
                            .hasMessageContaining(commodityFlowOccurence);
                });
    }

    @Test
    void unknownMeasurementUnitName_failsStartup() {
        contextRunner
                .withPropertyValues(PREFIX + "[0].measurement-unit-name=kWh")
                .run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(context.getStartupFailure())
                            .rootCause()
                            .hasMessageContaining("Unknown measurement unit name 'kWh'");
                });
    }

    @ParameterizedTest
    @ValueSource(strings = {" ", "1-1:1.8.0 G.04 ", " 1-1:1.8.0 G.04", "1-1:1.8.0 G.04-toolong-xyz"})
    void invalidObisCode_failsStartup(String obisCode) {
        contextRunner
                .withInitializer(context -> context.getEnvironment()
                                                   .getPropertySources()
                                                   .addFirst(new MapPropertySource(
                                                           "obisCode",
                                                           Map.of(PREFIX + "[0].obis-code", obisCode)
                                                   )))
                .run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(context.getStartupFailure())
                            .rootCause()
                            .isInstanceOf(BindValidationException.class)
                            .hasMessageContaining("obisCodeMapping[0].obisCode");
                });
    }

    @ParameterizedTest
    @ValueSource(strings = {"quantity-type", "commodity-flow-occurence", "measurement-unit-name"})
    void missingRequiredField_failsStartup(String property) {
        var properties = Stream.of(
                                       "obis-code=1-1:1.8.0 G.04",
                                       "quantity-type=Active Energy",
                                       "commodity-flow-occurence=consumption",
                                       "measurement-unit-name=KWH"
                               )
                               .filter(entry -> !entry.startsWith(property + "="))
                               .map(entry -> PREFIX + "[0]." + entry)
                               .toArray(String[]::new);

        new ApplicationContextRunner()
                .withUserConfiguration(EnableConfig.class)
                .withPropertyValues(properties)
                .run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(context.getStartupFailure())
                            .rootCause()
                            .isInstanceOf(BindValidationException.class)
                            .hasMessageContaining("obisCodeMapping[0].");
                });
    }

    @Configuration
    @EnableConfigurationProperties(ObisCodeMappingConfiguration.class)
    static class EnableConfig {}
}
