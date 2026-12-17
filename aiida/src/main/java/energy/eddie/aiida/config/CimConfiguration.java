// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.aiida.config;

import energy.eddie.cim.v1_12.StandardCodingSchemeTypeList;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration for the CIM documents AIIDA sends.
 *
 * @param nationalCodingScheme CIM coding scheme of the country AIIDA is operated in, e.g. {@code NAT} for Austria.
 *                             Used to identify AIIDA as market participant in the CIM documents it sends.
 */
@ConfigurationProperties(prefix = "aiida.cim")
public record CimConfiguration(StandardCodingSchemeTypeList nationalCodingScheme) {
}
