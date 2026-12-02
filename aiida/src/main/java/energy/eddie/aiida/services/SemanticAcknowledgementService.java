// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.aiida.services;

import energy.eddie.aiida.errors.SecretLoadingException;
import energy.eddie.aiida.errors.acknowledgement.InvalidSemanticAcknowledgementException;
import energy.eddie.aiida.errors.auth.UnauthorizedException;
import energy.eddie.aiida.errors.datasource.InvalidDataSourceTypeException;
import energy.eddie.aiida.errors.inbound.ProvisioningTypeNotConfiguredException;
import energy.eddie.aiida.errors.permission.PermissionNotFoundException;
import energy.eddie.aiida.models.datasource.mqtt.inbound.InboundDataSource;
import energy.eddie.aiida.models.datasource.mqtt.inbound.InboundProvisioningType;
import energy.eddie.aiida.models.permission.InboundPermission;
import energy.eddie.aiida.models.permission.Permission;
import energy.eddie.aiida.repositories.PermissionRepository;
import energy.eddie.aiida.services.inbound.AcknowledgementPublisher;
import energy.eddie.aiida.services.secrets.SecretsService;
import energy.eddie.api.agnostic.aiida.SemanticAcknowledgementDto;
import org.springframework.stereotype.Service;

import java.util.Objects;
import java.util.UUID;

@Service
public class SemanticAcknowledgementService {
    private final PermissionRepository permissionRepository;
    private final SecretsService secretsService;
    private final AcknowledgementPublisher acknowledgementPublisher;

    public SemanticAcknowledgementService(
            PermissionRepository permissionRepository,
            SecretsService secretsService,
            AcknowledgementPublisher acknowledgementPublisher
    ) {
        this.permissionRepository = permissionRepository;
        this.secretsService = secretsService;
        this.acknowledgementPublisher = acknowledgementPublisher;
    }

    public void acknowledgeFromRest(
            UUID permissionId,
            String accessCode,
            InboundProvisioningType provisioningType,
            SemanticAcknowledgementDto acknowledgement
    ) throws PermissionNotFoundException, InvalidDataSourceTypeException, ProvisioningTypeNotConfiguredException,
             SecretLoadingException, UnauthorizedException, InvalidSemanticAcknowledgementException {
        var permission = permission(permissionId);
        var dataSource = inboundDataSource(permission);
        var configuredType = dataSource.inboundProvisioningType();

        if (configuredType == InboundProvisioningType.NONE) {
            return;
        }
        if (configuredType != provisioningType || !configuredType.isRest()) {
            throw new ProvisioningTypeNotConfiguredException(permissionId, configuredType);
        }
        if (!Objects.equals(secretsService.loadSecret(dataSource.accessCode()), accessCode)) {
            throw new UnauthorizedException("Access code does not match for inbound permission " + permissionId);
        }

        acknowledge(permission, dataSource, acknowledgement);
    }

    public void acknowledgeFromMqtt(
            UUID permissionId,
            SemanticAcknowledgementDto acknowledgement
    ) throws PermissionNotFoundException, InvalidDataSourceTypeException, InvalidSemanticAcknowledgementException {
        var permission = permission(permissionId);
        var dataSource = inboundDataSource(permission);
        var provisioningType = dataSource.inboundProvisioningType();
        if (!provisioningType.isMqtt()) {
            return;
        }
        acknowledge(permission, dataSource, acknowledgement);
    }

    private void acknowledge(
            Permission permission,
            InboundDataSource dataSource,
            SemanticAcknowledgementDto acknowledgement
    ) throws InvalidSemanticAcknowledgementException {
        if (acknowledgement.permissionId() == null || acknowledgement.documentId() == null ||
            acknowledgement.documentId().isBlank() || acknowledgement.status() == null) {
            throw new InvalidSemanticAcknowledgementException("Semantic acknowledgement is missing required fields.");
        }
        if (!permission.id().equals(acknowledgement.permissionId())) {
            throw new InvalidSemanticAcknowledgementException(
                    "Acknowledgement permission ID does not match its destination.");
        }
        var dataNeed = permission.dataNeed();
        if (!(permission instanceof InboundPermission inboundPermission) ||
            !inboundPermission.supportsConnectionLimits()) {
            throw new InvalidSemanticAcknowledgementException("Permission does not support connection limits.");
        }
        if (dataNeed == null || !dataNeed.acknowledgementRequired()) {
            throw new InvalidSemanticAcknowledgementException("Permission does not request acknowledgements.");
        }

        acknowledgementPublisher.publishSemanticAcknowledgement(dataSource, acknowledgement);
    }

    private Permission permission(UUID permissionId) throws PermissionNotFoundException {
        return permissionRepository.findById(permissionId)
                                   .orElseThrow(() -> new PermissionNotFoundException(permissionId));
    }

    private InboundDataSource inboundDataSource(Permission permission) throws InvalidDataSourceTypeException {
        if (permission.dataSource() instanceof InboundDataSource inboundDataSource) {
            return inboundDataSource;
        }
        throw new InvalidDataSourceTypeException();
    }
}
