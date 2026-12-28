// SPDX-FileCopyrightText: 2025-2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.aiida.application.information;

import com.fasterxml.jackson.annotation.JsonProperty;
import energy.eddie.aiida.utils.MarketParticipantIds;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.springframework.data.annotation.CreatedDate;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "aiida_application_information")
@SuppressWarnings("NullAway")
public class ApplicationInformation {
    @Id
    @Column(name = "aiida_id")
    @JsonProperty
    private UUID aiidaId;

    @CreatedDate
    @SuppressWarnings("unused")
    private Instant createdAt;

    public ApplicationInformation() {
        this(UUID.randomUUID(), Instant.now());
    }

    public ApplicationInformation(UUID aiidaId, Instant createdAt) {
        this.aiidaId = aiidaId;
        this.createdAt = createdAt;
    }

    public UUID aiidaId() {
        return aiidaId;
    }

    /**
     * Identifies this AIIDA instance as market participant in CIM documents.
     */
    public String marketParticipantId() {
        return MarketParticipantIds.of(aiidaId);
    }
}
