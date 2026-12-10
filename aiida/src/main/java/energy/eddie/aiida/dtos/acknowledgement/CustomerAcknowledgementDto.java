// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.aiida.dtos.acknowledgement;

import jakarta.annotation.Nullable;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/**
 * An EMS response to a provisioned connection-limit document.
 */
public record CustomerAcknowledgementDto(
        @NotNull UUID permissionId,
        @NotBlank String documentId,
        @Min(1) int revisionNumber,
        @NotNull CustomerAcknowledgementStatus status,
        @Nullable String reason
) {}
