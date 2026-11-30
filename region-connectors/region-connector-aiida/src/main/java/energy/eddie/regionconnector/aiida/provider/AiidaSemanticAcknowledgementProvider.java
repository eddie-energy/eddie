// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.regionconnector.aiida.provider;

import energy.eddie.api.agnostic.MessageStream;
import energy.eddie.api.agnostic.aiida.SemanticAcknowledgementDto;
import energy.eddie.regionconnector.aiida.streams.IdentifiableStreams;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

@Component
public class AiidaSemanticAcknowledgementProvider {
    private final Flux<SemanticAcknowledgementDto> flux;

    public AiidaSemanticAcknowledgementProvider(IdentifiableStreams streams) {
        this.flux = streams.semanticAcknowledgementFlux();
    }

    @MessageStream(SemanticAcknowledgementDto.class)
    public Flux<SemanticAcknowledgementDto> getSemanticAcknowledgementStream() {
        return flux;
    }
}
