// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.regionconnector.at.eda.provider.v1_12;

import energy.eddie.cim.v1_12.vhd.CommodityDirectionKind;
import energy.eddie.cim.v1_12.vhd.QuantityDefinition;

import java.util.regex.Pattern;

/**
 * Derives the CIM 1.12 {@link QuantityDefinition} of an EDA time series from its OBIS code (MeterCode).
 * <p>
 * An OBIS code has the form {@code A-B:C.D.E}, optionally followed by an EDA suffix such as {@code G.01T}:
 * <ul>
 *     <li>A, medium: only {@code 1} (electricity) is supported.</li>
 *     <li>B, channel: not interpreted.</li>
 *     <li>C, measured quantity: {@code 1} active energy import → {@code consumption},
 *     {@code 2} active energy export → {@code production}.</li>
 *     <li>D, measurement type: {@code 8} time integral and {@code 9} energy per period →
 *     {@code Active Energy} / {@code Total}, {@code 7} instantaneous value → {@code Active Power} /
 *     {@code Instantaneous}, {@code 6} maximum value → {@code Active Power} / {@code Maximum}.</li>
 *     <li>E, tariff: only {@code 0} (all tariffs); values split by tariff are not supported.</li>
 *     <li>EDA suffix: not interpreted.</li>
 * </ul>
 * The unit is not part of the OBIS code and is set by the caller from the EDA time series.
 * <p>
 * Sources: IEC 62056-6-1 (OBIS object identification system), the DLMS User Association Blue Book, and the
 * ebUtilities code list for EDA meter codes.
 */
final class ObisQuantityDefinitions {
    private static final String ACTIVE_ENERGY = "Active Energy";
    private static final String ACTIVE_POWER = "Active Power";
    private static final String TOTAL = "Total";
    private static final String INSTANTANEOUS = "Instantaneous";
    private static final String MAXIMUM = "Maximum";
    private static final Pattern OBIS_CODE = Pattern.compile(
            "^(?<medium>\\d{1,3})-(?<channel>\\d{1,3}):(?<quantity>\\d{1,3})\\.(?<measurement>\\d{1,3})\\.(?<tariff>\\d{1,3})(?: \\S+)?$"
    );
    private static final int ELECTRICITY = 1;
    private static final int ACTIVE_ENERGY_IMPORT = 1;
    private static final int ACTIVE_ENERGY_EXPORT = 2;
    private static final int MAXIMUM_VALUE = 6;
    private static final int INSTANTANEOUS_VALUE = 7;
    private static final int TIME_INTEGRAL = 8;
    private static final int ENERGY_PER_PERIOD = 9;
    private static final int ALL_TARIFFS = 0;

    private ObisQuantityDefinitions() {
    }

    static QuantityDefinition from(String meterCode) {
        var matcher = OBIS_CODE.matcher(meterCode);
        if (!matcher.matches()) {
            throw new IllegalArgumentException("Meter code %s does not match OBIS code format A-B:C.D.E".formatted(meterCode));
        }
        var medium = Integer.parseInt(matcher.group("medium"));
        if (medium != ELECTRICITY) {
            throw new IllegalArgumentException("Unsupported medium: " + medium);
        }
        var commodityFlowOccurrence = commodityFlowOccurrence(Integer.parseInt(matcher.group("quantity")));
        var definition = measurementType(Integer.parseInt(matcher.group("measurement")));
        var tariff = Integer.parseInt(matcher.group("tariff"));
        if (tariff != ALL_TARIFFS) {
            throw new IllegalArgumentException("Unsupported tariff: " + tariff);
        }
        return definition.withCommodityFlowOccurence(commodityFlowOccurrence);
    }

    private static QuantityDefinition measurementType(int measurement) {
        return switch (measurement) {
            case TIME_INTEGRAL, ENERGY_PER_PERIOD -> new QuantityDefinition()
                    .withQuantityType(ACTIVE_ENERGY)
                    .withQuantityQualifier(TOTAL);
            case INSTANTANEOUS_VALUE -> new QuantityDefinition()
                    .withQuantityType(ACTIVE_POWER)
                    .withQuantityQualifier(INSTANTANEOUS);
            case MAXIMUM_VALUE -> new QuantityDefinition()
                    .withQuantityType(ACTIVE_POWER)
                    .withQuantityQualifier(MAXIMUM);
            default -> throw new IllegalArgumentException("Unsupported measurement type: " + measurement);
        };
    }

    private static CommodityDirectionKind commodityFlowOccurrence(int quantity) {
        return switch (quantity) {
            case ACTIVE_ENERGY_IMPORT -> CommodityDirectionKind.CONSUMPTION;
            case ACTIVE_ENERGY_EXPORT -> CommodityDirectionKind.PRODUCTION;
            default -> throw new IllegalArgumentException("Unsupported quantity: " + quantity);
        };
    }
}
