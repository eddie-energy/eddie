// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.aiida.config;

import energy.eddie.cim.v1_12.StandardCodingSchemeTypeList;
import org.springframework.boot.context.properties.ConfigurationPropertiesBinding;
import org.springframework.core.convert.converter.Converter;

/**
 * Binds coding schemes by their CIM value (e.g. {@code NAT}), as Spring would otherwise expect the enum constant name.
 * Imported by the application class instead of component scanned, so that test slices binding
 * {@link CimConfiguration} have it too.
 */
@ConfigurationPropertiesBinding
public class StandardCodingSchemeTypeListConverter implements Converter<String, StandardCodingSchemeTypeList> {
    @Override
    public StandardCodingSchemeTypeList convert(String source) {
        return StandardCodingSchemeTypeList.fromValue(source);
    }
}
