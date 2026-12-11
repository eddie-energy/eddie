// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.regionconnector.shared.cim.v1_12.vhd;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class VhdPointsTest {

    @Test
    void energyPoint_nestsQuantityAndQualityInEnergyQuantity() {
        var res = VhdPoints.energyPoint(3, new BigDecimal("1.5"), "A04");

        assertThat(res.getPosition()).isEqualTo(3);
        assertThat(res.getEnergyQuantity().getQuantity()).isEqualByComparingTo("1.5");
        assertThat(res.getEnergyQuantity().getQuality()).isEqualTo("A04");
        assertThat(res.getEnergyQuantity().getQuantityDefinition()).isNull();
        assertThat(res.getEnergyQuantity().getType()).isNull();
        assertThat(res.getEnergyQualityQuantity()).isNull();
    }

    @Test
    void energyQualityPoint_nestsQuantityAndQualityInEnergyQualityQuantity() {
        var res = VhdPoints.energyQualityPoint(1, new BigDecimal("2"), null);

        assertThat(res.getPosition()).isEqualTo(1);
        assertThat(res.getEnergyQualityQuantity().getQuantity()).isEqualByComparingTo("2");
        assertThat(res.getEnergyQualityQuantity().getQuality()).isNull();
        assertThat(res.getEnergyQualityQuantity().getQuantityDefinition()).isNull();
        assertThat(res.getEnergyQuantity()).isNull();
    }
}
