// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.aiida.utils;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MarketParticipantIdsTest {
    @Test
    void of_encodesFirst12BytesInto16Characters() {
        // When
        var marketParticipantId = MarketParticipantIds.of(UUID.fromString("72831e2c-a01c-41b8-9db6-3f51670df7a5"));

        // Then
        assertEquals("coMeLKAcQbidtj9R", marketParticipantId);
    }
}
