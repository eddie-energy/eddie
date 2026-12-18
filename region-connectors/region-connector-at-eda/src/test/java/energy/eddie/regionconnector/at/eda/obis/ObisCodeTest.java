// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.regionconnector.at.eda.obis;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class ObisCodeTest {
    @ParameterizedTest
    @CsvSource({
            "1-1:2.9.0 G.01,  1, 2, 9, 0",
            "1-1:2.9.0 G.01T, 1, 2, 9, 0",
            "1-1:1.9.0 G.01,  1, 1, 9, 0",
            "1-1:1.9.0 G.01T, 1, 1, 9, 0",
            "1-1:2.9.0 G.02,  1, 2, 9, 0",
            "1-1:2.9.0 G.03,  1, 2, 9, 0",
            "1-1:2.9.0 G.03R, 1, 2, 9, 0",
            "1-1:1.9.0 P.01,  1, 1, 9, 0",
            "1-1:2.9.0 P.01T, 1, 2, 9, 0",
            "1-1:2.9.0 P.01,  1, 2, 9, 0",
            "1-1:1.8.0,       1, 1, 8, 0",
            "7-1:3.9.1 G.01,  7, 3, 9, 1",
            "1-0:32.7.0,      1, 32, 7, 0",
    })
    void parse_validMeterCode_returnsObisCodeParts(
            String meterCode,
            int medium,
            int quantity,
            int measurementType,
            int tariff
    ) {
        // When
        var res = ObisCode.parse(meterCode);

        // Then
        assertThat(res).contains(new ObisCode(medium, quantity, measurementType, tariff));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
            "garbage",
            "1-1:1.9",
            "1-1:1.9.0P.01",
            " 1-1:1.9.0 P.01",
            "1-1:1.9.0 P.01 ",
            "1-1:1.9.0  P.01",
            "x-1:1.9.0 P.01",
            "1-1:1.9.0.0 P.01",
            "1234-1:1.9.0 P.01",
    })
    void parse_malformedMeterCode_returnsEmpty(String meterCode) {
        // When
        var res = ObisCode.parse(meterCode);

        // Then
        assertThat(res).isEmpty();
    }
}
