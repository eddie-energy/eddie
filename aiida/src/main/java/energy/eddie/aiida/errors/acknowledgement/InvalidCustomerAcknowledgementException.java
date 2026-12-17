// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.aiida.errors.acknowledgement;

public class InvalidCustomerAcknowledgementException extends Exception {
    public InvalidCustomerAcknowledgementException(String message) {
        super(message);
    }
}
