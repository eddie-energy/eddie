// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.regionconnector.at.eda.obis;

import org.jspecify.annotations.Nullable;

import java.util.Optional;
import java.util.regex.Pattern;

public record ObisCode(int medium, int quantity, int measurementType, int tariff) {
    public static final int ELECTRICITY = 1;
    public static final int ACTIVE_ENERGY_IMPORT = 1;
    public static final int ACTIVE_ENERGY_EXPORT = 2;
    public static final int ENERGY_PER_PERIOD = 9;
    public static final int TOTAL = 0;

    private static final Pattern PATTERN = Pattern.compile(
            "^(\\d{1,3})-\\d{1,3}:(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})(?: \\S+)?$"
    );

    public static Optional<ObisCode> parse(@Nullable String meterCode) {
        if (meterCode == null) {
            return Optional.empty();
        }
        var matcher = PATTERN.matcher(meterCode);
        if (!matcher.matches()) {
            return Optional.empty();
        }
        return Optional.of(new ObisCode(
                Integer.parseInt(matcher.group(1)),
                Integer.parseInt(matcher.group(2)),
                Integer.parseInt(matcher.group(3)),
                Integer.parseInt(matcher.group(4))
        ));
    }
}
