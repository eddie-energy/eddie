// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.aiida.web;

import energy.eddie.aiida.errors.SecretLoadingException;
import energy.eddie.aiida.errors.acknowledgement.InvalidSemanticAcknowledgementException;
import energy.eddie.aiida.errors.auth.UnauthorizedException;
import energy.eddie.aiida.errors.datasource.InvalidDataSourceTypeException;
import energy.eddie.aiida.errors.inbound.ProvisioningTypeNotConfiguredException;
import energy.eddie.aiida.errors.permission.PermissionNotFoundException;
import energy.eddie.aiida.models.datasource.mqtt.inbound.InboundProvisioningType;
import energy.eddie.aiida.services.SemanticAcknowledgementService;
import energy.eddie.api.agnostic.aiida.SemanticAcknowledgementDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Controller
@RequestMapping("/inbound")
@Tag(name = "EMS Controller")
public class EMSController {
    private final SemanticAcknowledgementService acknowledgementService;

    public EMSController(SemanticAcknowledgementService acknowledgementService) {
        this.acknowledgementService = acknowledgementService;
    }

    @Operation(summary = "Report the semantic processing result of a provisioned connection-limit document.")
    @PostMapping("/{permissionId}/semantic-acknowledgements")
    public ResponseEntity<Void> acknowledge(
            @PathVariable UUID permissionId,
            @RequestHeader(value = "X-API-Key", required = false) String bearerKey,
            @RequestParam(value = "apiKey", required = false) String queryKey,
            @Valid @RequestBody SemanticAcknowledgementDto acknowledgement
    ) throws UnauthorizedException, PermissionNotFoundException, InvalidDataSourceTypeException,
             ProvisioningTypeNotConfiguredException, SecretLoadingException, InvalidSemanticAcknowledgementException {
        if (bearerKey != null && !bearerKey.isBlank()) {
            acknowledgementService.acknowledgeFromRest(
                    permissionId,
                    bearerKey,
                    InboundProvisioningType.REST_BEARER,
                    acknowledgement
            );
            return ResponseEntity.noContent().build();
        }
        if (queryKey != null && !queryKey.isBlank()) {
            acknowledgementService.acknowledgeFromRest(
                    permissionId,
                    queryKey,
                    InboundProvisioningType.REST_API_TOKEN,
                    acknowledgement
            );
            return ResponseEntity.noContent().build();
        }
        throw new UnauthorizedException("API key missing: provide X-API-Key header or apiKey query parameter.");
    }
}
