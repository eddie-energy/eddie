// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.regionconnector.at.eda.provider.v1_12;

import energy.eddie.cim.v1_12.vhd.CommodityDirectionKind;
import energy.eddie.cim.v1_12.vhd.QuantityDefinition;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertEquals;

class ObisQuantityDefinitionsTest {
    @ParameterizedTest
    @CsvSource({
            "1-1:1.9.0 G.01,  Active Energy, Total,         CONSUMPTION",
            "1-1:2.9.0 G.03R, Active Energy, Total,         PRODUCTION",
            "1-1:1.8.0 P.01,  Active Energy, Total,         CONSUMPTION",
            "1-1:2.8.0 P.01,  Active Energy, Total,         PRODUCTION",
            "1-1:1.7.0 P.01,  Active Power,  Instantaneous, CONSUMPTION",
            "1-1:2.7.0 P.01,  Active Power,  Instantaneous, PRODUCTION",
            "1-1:1.6.0 P.01,  Active Power,  Maximum,       CONSUMPTION",
            "1-1:2.6.0 P.01,  Active Power,  Maximum,       PRODUCTION",
            "1-1:1.9.0,       Active Energy, Total,         CONSUMPTION",
    })
    void from_supportedObisCode_derivesQuantityDefinition(
            String meterCode,
            String quantityType,
            String qualifier,
            CommodityDirectionKind commodityFlowOccurrence
    ) {
        // When
        var res = ObisQuantityDefinitions.from(meterCode);

        // Then
        assertThat(res)
                .usingRecursiveComparison()
                .isEqualTo(new QuantityDefinition()
                                   .withQuantityType(quantityType)
                                   .withCommodityFlowOccurence(commodityFlowOccurrence)
                                   .withQuantityQualifier(qualifier));
    }

    @Test
    void from_meterCodeWithUnscopedSuffix_isDerivedFromObisCode() {
        // When
        var res = ObisQuantityDefinitions.from("1-1:1.9.0 X.99");

        // Then
        assertEquals(CommodityDirectionKind.CONSUMPTION, res.getCommodityFlowOccurence());
    }

    @ParameterizedTest
    @CsvSource({
            "garbage,          does not match OBIS code format",
            "1-1:1.9.0P.01,    does not match OBIS code format",
            "1-1:1.9.0 G 01,   does not match OBIS code format",
            "7-1:1.9.0 G.01,   Unsupported medium: 7",
            "1-1:3.9.0 P.01,   Unsupported quantity: 3",
            "1-1:1.4.0 P.01,   Unsupported measurement type: 4",
            "1-1:1.5.0 P.01,   Unsupported measurement type: 5",
            "1-1:1.9.1 G.01,   Unsupported tariff: 1",
    })
    void from_unsupportedObisCode_throwsWithReason(String meterCode, String reason) {
        // When & Then
        assertThatThrownBy(() -> ObisQuantityDefinitions.from(meterCode))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining(reason);
    }
}
