// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.regionconnector.at.eda.obis;

import energy.eddie.cim.v1_12.StandardDirectionTypeList;
import energy.eddie.cim.v1_12.vhd.CommodityDirectionKind;

public enum CommodityFlowOccurence {
    CONSUMPTION(CommodityDirectionKind.CONSUMPTION, StandardDirectionTypeList.DOWN),
    PRODUCTION(CommodityDirectionKind.PRODUCTION, StandardDirectionTypeList.UP);

    private final CommodityDirectionKind commodityDirectionKind;
    private final StandardDirectionTypeList flowDirection;

    CommodityFlowOccurence(CommodityDirectionKind commodityDirectionKind, StandardDirectionTypeList flowDirection) {
        this.commodityDirectionKind = commodityDirectionKind;
        this.flowDirection = flowDirection;
    }

    public CommodityDirectionKind commodityDirectionKind() {
        return commodityDirectionKind;
    }

    public StandardDirectionTypeList flowDirection() {
        return flowDirection;
    }
}
