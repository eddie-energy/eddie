// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.regionconnector.shared.cim.v1_12.vhd;

import energy.eddie.cim.v1_12.vhd.Point;
import energy.eddie.cim.v1_12.vhd.Quantity;

import java.math.BigDecimal;

public final class VhdPoints {
    private VhdPoints() {
    }

    public static Point energyPoint(int position, BigDecimal quantity) {
        return new Point()
                .withPosition(position)
                .withEnergyQuantity(new Quantity().withQuantity(quantity));
    }
}
