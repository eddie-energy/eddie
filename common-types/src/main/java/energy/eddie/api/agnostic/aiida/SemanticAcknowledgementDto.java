// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.api.agnostic.aiida;

import jakarta.annotation.Nullable;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/**
 * Semantic processing result reported by an EMS and forwarded by AIIDA to EDDIE.
 */
public record SemanticAcknowledgementDto(
        @NotNull UUID permissionId,
        @NotBlank String documentId,
        @Min(1) int revisionNumber,
        @NotNull SemanticAcknowledgementStatus status,
        @Nullable String reason
) {
    public static final String TOPIC_SUFFIX = "semantic-acknowledgement";
}
