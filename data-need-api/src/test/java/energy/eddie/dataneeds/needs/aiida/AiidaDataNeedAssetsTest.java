// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.dataneeds.needs.aiida;

import energy.eddie.api.agnostic.aiida.AiidaAsset;
import energy.eddie.dataneeds.needs.DataNeed;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.params.provider.Arguments.arguments;

class AiidaDataNeedAssetsTest {
    private static final String TEMPLATE = """
            {
              "type": "%s",
              "id": "c1a4cb5a-4b2b-4d6c-9a3c-1f2e3d4c5b6a",
              "name": "AIIDA data need",
              "description": "Description",
              "purpose": "Purpose",
              "policyLink": "https://example.com/toc",
              "duration": {"type": "relativeDuration", "durationStart": "P0D", "durationEnd": "P10D"},
              "transmissionSchedule": "*/5 * * * * *",
              "schemas": ["SMART-METER-P1-RAW"]%s
            }
            """;
    private final ObjectMapper mapper = JsonMapper.builder().build();

    @ParameterizedTest
    @MethodSource("assetCases")
    void givenAssets_whenDeserialize_thenAssetsMatch(String assetsJson, Set<AiidaAsset> expectedAssets) {
        // When
        var dataNeed = read(assetsJson);

        // Then
        assertEquals(expectedAssets, dataNeed.assets());
    }

    @Test
    void givenSingleAsset_whenSerialize_thenAssetsAreWrittenAsList() {
        // Given
        var dataNeed = read(", \"assets\": [\"SUBMETER\"]");

        // When
        var json = mapper.writeValueAsString(dataNeed);

        // Then
        assertTrue(json.contains("\"assets\":[\"SUBMETER\"]"), json);
        assertFalse(json.contains("\"asset\":"), json);
    }

    private static Stream<Arguments> assetCases() {
        return Stream.of(
                arguments("", Set.of()),
                arguments(", \"assets\": null", Set.of()),
                arguments(", \"assets\": []", Set.of()),
                arguments(", \"assets\": [\"SUBMETER\"]", Set.of(AiidaAsset.SUBMETER)),
                arguments(", \"assets\": [\"CONNECTION-AGREEMENT-POINT\", \"SUBMETER\"]",
                          Set.of(AiidaAsset.CONNECTION_AGREEMENT_POINT, AiidaAsset.SUBMETER))
        );
    }

    private OutboundAiidaDataNeed read(String assetsJson) {
        return (OutboundAiidaDataNeed) mapper.readValue(TEMPLATE.formatted(OutboundAiidaDataNeed.DISCRIMINATOR_VALUE,
                                                                           assetsJson), DataNeed.class);
    }
}
