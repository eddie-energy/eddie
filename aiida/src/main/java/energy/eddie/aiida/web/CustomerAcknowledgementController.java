// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.aiida.web;

import energy.eddie.aiida.dtos.acknowledgement.CustomerAcknowledgementDto;
import energy.eddie.aiida.errors.SecretLoadingException;
import energy.eddie.aiida.errors.acknowledgement.InvalidCustomerAcknowledgementException;
import energy.eddie.aiida.errors.auth.UnauthorizedException;
import energy.eddie.aiida.errors.datasource.InvalidDataSourceTypeException;
import energy.eddie.aiida.errors.inbound.ProvisioningTypeNotConfiguredException;
import energy.eddie.aiida.errors.permission.PermissionNotFoundException;
import energy.eddie.aiida.models.datasource.mqtt.inbound.InboundProvisioningType;
import energy.eddie.aiida.services.CustomerAcknowledgementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Controller
@RequestMapping("/inbound")
@Tag(name = "Acknowledgement")
public class CustomerAcknowledgementController {
    private final CustomerAcknowledgementService acknowledgementService;

    public CustomerAcknowledgementController(CustomerAcknowledgementService acknowledgementService) {
        this.acknowledgementService = acknowledgementService;
    }

    @Operation(summary = "Report the semantic processing result of a provisioned connection-limit document.")
    @PostMapping("/{permissionId}/acknowledgement")
    public ResponseEntity<Void> acknowledge(
            @PathVariable UUID permissionId,
            @RequestHeader(value = "X-API-Key", required = false) String bearerKey,
            @RequestParam(value = "apiKey", required = false) String queryKey,
            @Valid @RequestBody CustomerAcknowledgementDto acknowledgement
    ) throws UnauthorizedException, PermissionNotFoundException, InvalidDataSourceTypeException,
             ProvisioningTypeNotConfiguredException, SecretLoadingException, InvalidCustomerAcknowledgementException {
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
