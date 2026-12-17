// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.aiida.models.permission;

import energy.eddie.cim.v1_12.StandardCodingSchemeTypeList;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/**
 * Persists coding schemes by their CIM value (e.g. {@code NAT}) instead of the enum constant name.
 */
@Converter
public class StandardCodingSchemeTypeListAttributeConverter implements AttributeConverter<StandardCodingSchemeTypeList, String> {
    @Override
    public String convertToDatabaseColumn(StandardCodingSchemeTypeList codingScheme) {
        return codingScheme.value();
    }

    @Override
    public StandardCodingSchemeTypeList convertToEntityAttribute(String codingScheme) {
        return StandardCodingSchemeTypeList.fromValue(codingScheme);
    }
}
