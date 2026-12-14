// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.regionconnector.shared.cim.v1_12.vhd;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class VhdPointsTest {

    @Test
    void energyPoint_nestsOnlyQuantityInEnergyQuantity() {
        var res = VhdPoints.energyPoint(3, new BigDecimal("1.5"));

        assertThat(res.getPosition()).isEqualTo(3);
        assertThat(res.getEnergyQuantity().getQuantity()).isEqualByComparingTo("1.5");
        assertThat(res.getEnergyQuantity().getQuality()).isNull();
        assertThat(res.getEnergyQuantity().getQuantityDefinition()).isNull();
        assertThat(res.getEnergyQuantity().getType()).isNull();
        assertThat(res.getEnergyQualityQuantity()).isNull();
    }
}
