// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.api.agnostic.aiida;

/**
 * Result reported by an EMS after semantically processing a provisioned document.
 */
public enum SemanticAcknowledgementStatus {
    ACCEPTED,
    REJECTED
}
