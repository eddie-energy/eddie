// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.regionconnector.at.eda.config;

import energy.eddie.regionconnector.shared.cim.v1_12.QuantityTypeKind;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Validated
@ConfigurationProperties("region-connector.at.eda")
public record MeterCodeMappingConfiguration(@Valid @NotEmpty List<MeterCodeMapping> meterCodeMapping) {
    public static final int MAX_METER_CODE_LENGTH = 25;

    public MeterCodeMappingConfiguration {
        meterCodeMapping = meterCodeMapping == null ? List.of() : List.copyOf(meterCodeMapping);
        rejectDuplicates(meterCodeMapping);
        rejectQuantityTypeKindsWithoutCommodityFlow(meterCodeMapping);
    }

    public Optional<QuantityTypeKind> quantityTypeKindFor(@Nullable String meterCode) {
        if (meterCode == null) {
            return Optional.empty();
        }
        return meterCodeMapping.stream()
                               .filter(mapping -> meterCode.equals(mapping.meterCode()))
                               .map(MeterCodeMapping::quantityTypeKind)
                               .findFirst();
    }

    private static void rejectDuplicates(List<MeterCodeMapping> mappings) {
        Map<String, Integer> indexByMeterCode = new HashMap<>();
        for (int i = 0; i < mappings.size(); i++) {
            var meterCode = mappings.get(i).meterCode();
            if (meterCode == null) {
                continue;
            }
            var previous = indexByMeterCode.putIfAbsent(meterCode, i);
            if (previous != null) {
                throw new IllegalArgumentException(
                        "Duplicate meter code '%s' in region-connector.at.eda.meter-code-mapping[%d] and [%d]"
                                .formatted(meterCode, previous, i)
                );
            }
        }
    }

    private static void rejectQuantityTypeKindsWithoutCommodityFlow(List<MeterCodeMapping> mappings) {
        for (int i = 0; i < mappings.size(); i++) {
            var kind = mappings.get(i).quantityTypeKind();
            if (kind != null && kind.commodityFlowOccurence() == null) {
                throw new IllegalArgumentException(
                        "Quantity type kind %s in region-connector.at.eda.meter-code-mapping[%d] has no commodity flow and cannot describe an EDA time series"
                                .formatted(kind, i)
                );
            }
        }
    }

    public record MeterCodeMapping(
            @NotBlank
            @Size(max = MAX_METER_CODE_LENGTH)
            @Pattern(regexp = "\\S(.*\\S)?", message = "must not start or end with whitespace")
            String meterCode,
            @NotNull QuantityTypeKind quantityTypeKind
    ) {}
}
