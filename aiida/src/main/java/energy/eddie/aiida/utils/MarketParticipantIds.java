// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.aiida.utils;

import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.Base64;
import java.util.UUID;

/**
 * Derives market participant IDs for CIM documents, whose {@code PartyID_String} is limited to 16 characters.
 */
public final class MarketParticipantIds {
    private MarketParticipantIds() {
    }

    /**
     * Base64url-encodes the first 12 bytes (96 bits) of the passed ID, which is the most that fits into 16 characters.
     */
    public static String of(UUID id) {
        var bytes = ByteBuffer.allocate(Long.BYTES * 2)
                              .putLong(id.getMostSignificantBits())
                              .putLong(id.getLeastSignificantBits())
                              .array();
        // 12 bytes encode to exactly 16 characters without padding
        return Base64.getUrlEncoder().encodeToString(Arrays.copyOf(bytes, 12));
    }
}
