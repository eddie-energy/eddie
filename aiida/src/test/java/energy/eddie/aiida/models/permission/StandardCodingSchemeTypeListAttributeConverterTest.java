// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.aiida.models.permission;

import energy.eddie.cim.v1_12.StandardCodingSchemeTypeList;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StandardCodingSchemeTypeListAttributeConverterTest {
    private final StandardCodingSchemeTypeListAttributeConverter converter = new StandardCodingSchemeTypeListAttributeConverter();

    @Test
    void convertToDatabaseColumn_returnsCimValue() {
        assertEquals("NAT", converter.convertToDatabaseColumn(StandardCodingSchemeTypeList.AUSTRIA_NATIONAL_CODING_SCHEME));
    }

    @Test
    void convertToEntityAttribute_returnsCodingScheme() {
        assertEquals(StandardCodingSchemeTypeList.AUSTRIA_NATIONAL_CODING_SCHEME, converter.convertToEntityAttribute("NAT"));
    }
}
