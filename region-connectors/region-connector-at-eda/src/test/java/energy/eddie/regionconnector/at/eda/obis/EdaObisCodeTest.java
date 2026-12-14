// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.regionconnector.at.eda.obis;

import energy.eddie.cim.v1_12.vhd.CommodityDirectionKind;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

class EdaObisCodeTest {

    @ParameterizedTest
    @CsvSource({
            "1-1:1.9.0 P.01,  CONSUMPTION",
            "1-1:1.9.0 G.01,  CONSUMPTION",
            "1-1:1.9.0 G.01T, CONSUMPTION",
            "1-1:2.9.0 P.01,  PRODUCTION",
            "1-1:2.9.0 P.01T, PRODUCTION",
            "1-1:2.9.0 G.01,  PRODUCTION",
            "1-1:2.9.0 G.01T, PRODUCTION",
            "1-1:2.9.0 G.02,  PRODUCTION",
            "1-1:2.9.0 G.03,  PRODUCTION",
            "1-1:2.9.0 G.03R, PRODUCTION",
    })
    void fromCode_builtInObisCode_buildsItsQuantityDefinition(String code, CommodityDirectionKind flow) {
        // When
        var obisCode = EdaObisCode.fromCode(code);

        // Then
        assertThat(obisCode).hasValueSatisfying(value -> {
            var definition = value.toQuantityDefinition();
            assertThat(value.code()).isEqualTo(code);
            assertThat(definition.getMRID()).isNull();
            assertThat(definition.getQuantityType()).isEqualTo("Active Energy");
            assertThat(definition.getCommodityFlowOccurence()).isEqualTo(flow);
            assertThat(definition.getQuantityQualifier()).isEqualTo("Total");
            assertThat(definition.getMeasurementUnitName()).isEqualTo("KWH");
        });
    }

    @Test
    void toQuantityDefinition_returnsNewInstanceEachTime() {
        assertThat(EdaObisCode.CONSUMPTION_P01.toQuantityDefinition())
                .isNotSameAs(EdaObisCode.CONSUMPTION_P01.toQuantityDefinition());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"1-1:1.8.0 P.01", "1-1:1.9.0", "1-1:1.9.0 p.01", " 1-1:1.9.0 P.01"})
    void fromCode_unknownObisCode_returnsEmpty(String code) {
        assertThat(EdaObisCode.fromCode(code)).isEmpty();
    }

    @Test
    void codes_areUnique() {
        assertThat(Arrays.stream(EdaObisCode.values()).map(EdaObisCode::code)).doesNotHaveDuplicates().hasSize(10);
    }
}
