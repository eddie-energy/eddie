// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.aiida.errors.acknowledgement;

public class InvalidSemanticAcknowledgementException extends Exception {
    public InvalidSemanticAcknowledgementException(String message) {
        super(message);
    }
}
