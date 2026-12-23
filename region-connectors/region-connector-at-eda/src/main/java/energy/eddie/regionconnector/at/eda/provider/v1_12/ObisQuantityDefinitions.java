// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.regionconnector.at.eda.provider.v1_12;

import energy.eddie.cim.v1_12.vhd.CommodityDirectionKind;
import energy.eddie.cim.v1_12.vhd.QuantityDefinition;

import java.util.regex.Pattern;

/**
 * Derives the CIM 1.12 {@link QuantityDefinition} of an EDA time series from its OBIS code (MeterCode).
 * <p>
 * An OBIS code has the form {@code A-B:C.D.E}, optionally followed by a suffix such as {@code G.01T}:
 * <ul>
 *     <li>A, medium: only {@code 1} (electricity) is supported.</li>
 *     <li>B, channel: not interpreted.</li>
 *     <li>C, direction: {@code 1} supply to the customer → {@code consumption},
 *     {@code 2} supply by the customer → {@code production}.</li>
 *     <li>D, type of value: only {@code 9} (energy value) is supported.</li>
 *     <li>E, tariff: not interpreted.</li>
 *     <li>Suffix: not interpreted.</li>
 * </ul>
 * The unit is not part of the OBIS code and is set by the caller from the EDA time series.
 * <p>
 * Source: <a href="https://www.e-control.at/documents/1785851/1811597/SoMa_6_V3.4_en.pdf">E-Control, Electricity
 * Market Code, Chapter 6, V3.4</a>.
 */
final class ObisQuantityDefinitions {
    private static final Pattern OBIS_CODE = Pattern.compile(
            "^(?<medium>\\d{1,3})-\\d{1,3}:(?<direction>\\d{1,3})\\.(?<valueType>\\d{1,3})\\.\\d{1,3}(?: \\S+)?$"
    );

    private ObisQuantityDefinitions() {
    }

    static QuantityDefinition from(String meterCode) {
        var matcher = OBIS_CODE.matcher(meterCode);
        if (!matcher.matches()) {
            throw new IllegalArgumentException("Meter code %s does not match OBIS code format A-B:C.D.E".formatted(meterCode));
        }
        var medium = matcher.group("medium");
        if (!medium.equals("1")) {
            throw new IllegalArgumentException("Unsupported medium: " + medium);
        }
        var valueType = matcher.group("valueType");
        if (!valueType.equals("9")) {
            throw new IllegalArgumentException("Unsupported type of value: " + valueType);
        }
        return new QuantityDefinition()
                .withQuantityType("Active Energy")
                .withQuantityQualifier("Total")
                .withCommodityFlowOccurence(commodityFlowOccurrence(matcher.group("direction")));
    }

    private static CommodityDirectionKind commodityFlowOccurrence(String direction) {
        return switch (direction) {
            case "1" -> CommodityDirectionKind.CONSUMPTION;
            case "2" -> CommodityDirectionKind.PRODUCTION;
            default -> throw new IllegalArgumentException("Unsupported direction: " + direction);
        };
    }
}
