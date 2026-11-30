// SPDX-FileCopyrightText: 2025-2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.regionconnector.aiida.streams;

import energy.eddie.api.agnostic.aiida.SemanticAcknowledgementDto;
import energy.eddie.cim.agnostic.OpaqueEnvelope;
import energy.eddie.cim.agnostic.RawDataMessage;
import energy.eddie.cim.v1_12.ack.AcknowledgementEnvelope;
import energy.eddie.cim.v1_12.recmmoe.RECMMOEEnvelope;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;

@Component
public class IdentifiableStreams {
    private final Sinks.Many<energy.eddie.cim.v1_04.rtd.RTDEnvelope> nearRealTimeDataCimV104Sink;
    private final Sinks.Many<energy.eddie.cim.v1_12.rtd.RTDEnvelope> nearRealTimeDataCimV112Sink;
    private final Sinks.Many<RECMMOEEnvelope> minMaxEnvelopeCimV112Sink;
    private final Sinks.Many<AcknowledgementEnvelope> acknowledgementCimSink;
    private final Sinks.Many<SemanticAcknowledgementDto> semanticAcknowledgementSink;
    private final Sinks.Many<OpaqueEnvelope> opaqueEnvelopeSink;
    private final Sinks.Many<RawDataMessage> rawDataMessageSink;

    public IdentifiableStreams(
            Sinks.Many<energy.eddie.cim.v1_04.rtd.RTDEnvelope> nearRealTimeDataCimV104Sink,
            Sinks.Many<energy.eddie.cim.v1_12.rtd.RTDEnvelope> nearRealTimeDataCimV112Sink,
            Sinks.Many<RECMMOEEnvelope> minMaxEnvelopeCimV112Sink,
            Sinks.Many<AcknowledgementEnvelope> acknowledgementCimSink,
            Sinks.Many<SemanticAcknowledgementDto> semanticAcknowledgementSink,
            Sinks.Many<OpaqueEnvelope> opaqueEnvelopeSink,
            Sinks.Many<RawDataMessage> rawDataMessageSink
    ) {
        this.nearRealTimeDataCimV104Sink = nearRealTimeDataCimV104Sink;
        this.nearRealTimeDataCimV112Sink = nearRealTimeDataCimV112Sink;
        this.minMaxEnvelopeCimV112Sink = minMaxEnvelopeCimV112Sink;
        this.acknowledgementCimSink = acknowledgementCimSink;
        this.semanticAcknowledgementSink = semanticAcknowledgementSink;
        this.opaqueEnvelopeSink = opaqueEnvelopeSink;
        this.rawDataMessageSink = rawDataMessageSink;
    }

    public Flux<energy.eddie.cim.v1_04.rtd.RTDEnvelope> nearRealTimeDataCimV104Flux() {
        return nearRealTimeDataCimV104Sink.asFlux();
    }

    public Flux<energy.eddie.cim.v1_12.rtd.RTDEnvelope> nearRealTimeDataCimV112Flux() {
        return nearRealTimeDataCimV112Sink.asFlux();
    }

    public Flux<RECMMOEEnvelope> minMaxEnvelopeCimV112Flux() {
        return minMaxEnvelopeCimV112Sink.asFlux();
    }

    public Flux<AcknowledgementEnvelope> acknowledgementCimFlux() {
        return acknowledgementCimSink.asFlux();
    }

    public Flux<SemanticAcknowledgementDto> semanticAcknowledgementFlux() {
        return semanticAcknowledgementSink.asFlux();
    }

    public Flux<OpaqueEnvelope> opaqueEnvelopeFlux() {
        return opaqueEnvelopeSink.asFlux();
    }

    public Flux<RawDataMessage> rawDataMessageFlux() {
        return rawDataMessageSink.asFlux();
    }
}
