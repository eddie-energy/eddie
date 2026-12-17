// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.aiida.adapters.datasource.inbound.ack;

import energy.eddie.aiida.services.ApplicationInformationService;
import tools.jackson.databind.ObjectMapper;

public abstract class BaseAckFormatterStrategy extends BaseAcknowledgementFormatter
        implements AckFormatterStrategy {
    protected BaseAckFormatterStrategy(
            ApplicationInformationService applicationInformationService,
            ObjectMapper objectMapper
    ) {
        super(applicationInformationService, objectMapper);
    }
}
