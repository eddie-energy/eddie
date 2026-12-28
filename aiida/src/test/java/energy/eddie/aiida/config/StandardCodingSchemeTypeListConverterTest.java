// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.aiida.config;

import energy.eddie.cim.v1_12.StandardCodingSchemeTypeList;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class StandardCodingSchemeTypeListConverterTest {
    private final StandardCodingSchemeTypeListConverter converter = new StandardCodingSchemeTypeListConverter();

    @Test
    void convert_withCimValue_returnsCodingScheme() {
        assertEquals(StandardCodingSchemeTypeList.AUSTRIA_NATIONAL_CODING_SCHEME, converter.convert("NAT"));
    }

    @Test
    void convert_withInvalidValue_throws() {
        assertThrows(IllegalArgumentException.class, () -> converter.convert("aiida"));
    }
}
