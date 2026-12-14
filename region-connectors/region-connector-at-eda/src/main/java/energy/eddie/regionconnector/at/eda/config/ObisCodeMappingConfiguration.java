// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.regionconnector.at.eda.config;

import energy.eddie.cim.v1_12.StandardUnitOfMeasureTypeList;
import energy.eddie.cim.v1_12.vhd.CommodityDirectionKind;
import energy.eddie.cim.v1_12.vhd.QuantityDefinition;
import energy.eddie.regionconnector.at.eda.obis.EdaObisCode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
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
public record ObisCodeMappingConfiguration(@Valid List<ObisCodeMapping> obisCodeMapping) {
    public static final int MAX_OBIS_CODE_LENGTH = 25;
    private static final String PROPERTY = "region-connector.at.eda.obis-code-mapping";

    public ObisCodeMappingConfiguration {
        obisCodeMapping = obisCodeMapping == null ? List.of() : List.copyOf(obisCodeMapping);
        rejectBuiltInObisCodes(obisCodeMapping);
        rejectDuplicates(obisCodeMapping);
        rejectUnsupportedCommodityFlows(obisCodeMapping);
        rejectUnknownMeasurementUnits(obisCodeMapping);
    }

    public Optional<QuantityDefinition> quantityDefinitionFor(@Nullable String obisCode) {
        if (obisCode == null) {
            return Optional.empty();
        }
        return EdaObisCode.fromCode(obisCode)
                          .map(EdaObisCode::toQuantityDefinition)
                          .or(() -> configuredQuantityDefinitionFor(obisCode));
    }

    private Optional<QuantityDefinition> configuredQuantityDefinitionFor(String obisCode) {
        return obisCodeMapping.stream()
                              .filter(mapping -> obisCode.equals(mapping.obisCode()))
                              .map(ObisCodeMapping::toQuantityDefinition)
                              .findFirst();
    }

    private static void rejectBuiltInObisCodes(List<ObisCodeMapping> mappings) {
        for (int i = 0; i < mappings.size(); i++) {
            var obisCode = mappings.get(i).obisCode();
            if (EdaObisCode.fromCode(obisCode).isPresent()) {
                throw new IllegalArgumentException(
                        "OBIS code '%s' in %s[%d] is already mapped by EDDIE and cannot be redefined"
                                .formatted(obisCode, PROPERTY, i)
                );
            }
        }
    }

    private static void rejectDuplicates(List<ObisCodeMapping> mappings) {
        Map<String, Integer> indexByObisCode = new HashMap<>();
        for (int i = 0; i < mappings.size(); i++) {
            var obisCode = mappings.get(i).obisCode();
            if (obisCode == null) {
                continue;
            }
            var previous = indexByObisCode.putIfAbsent(obisCode, i);
            if (previous != null) {
                throw new IllegalArgumentException(
                        "Duplicate OBIS code '%s' in %s[%d] and [%d]".formatted(obisCode, PROPERTY, previous, i)
                );
            }
        }
    }

    private static void rejectUnsupportedCommodityFlows(List<ObisCodeMapping> mappings) {
        for (int i = 0; i < mappings.size(); i++) {
            var flow = mappings.get(i).commodityFlowOccurence();
            if (flow != null && flow != CommodityDirectionKind.CONSUMPTION && flow != CommodityDirectionKind.PRODUCTION) {
                throw new IllegalArgumentException(
                        "Commodity flow occurence '%s' in %s[%d] is not supported, use consumption or production"
                                .formatted(flow.value(), PROPERTY, i)
                );
            }
        }
    }

    private static void rejectUnknownMeasurementUnits(List<ObisCodeMapping> mappings) {
        for (int i = 0; i < mappings.size(); i++) {
            var unit = mappings.get(i).measurementUnitName();
            if (unit != null && !unit.isBlank() && !isKnownMeasurementUnit(unit)) {
                throw new IllegalArgumentException(
                        "Unknown measurement unit name '%s' in %s[%d]".formatted(unit, PROPERTY, i)
                );
            }
        }
    }

    private static boolean isKnownMeasurementUnit(String unit) {
        try {
            StandardUnitOfMeasureTypeList.fromValue(unit);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    public record ObisCodeMapping(
            @NotNull
            @Size(max = MAX_OBIS_CODE_LENGTH)
            @Pattern(regexp = "\\S(.*\\S)?", message = "must not start or end with whitespace")
            String obisCode,
            @NotBlank String quantityType,
            @NotNull CommodityDirectionKind commodityFlowOccurence,
            @Nullable String quantityQualifier,
            @NotBlank String measurementUnitName
    ) {
        QuantityDefinition toQuantityDefinition() {
            return EdaObisCode.quantityDefinition(quantityType, commodityFlowOccurence, quantityQualifier, measurementUnitName);
        }
    }
}
