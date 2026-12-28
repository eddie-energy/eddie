// SPDX-FileCopyrightText: 2024-2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.regionconnector.aiida.services;

import energy.eddie.api.agnostic.ApplicationInformationAware;
import energy.eddie.api.agnostic.aiida.AiidaPermissionRequestsDto;
import energy.eddie.api.agnostic.aiida.AiidaSchema;
import energy.eddie.api.agnostic.aiida.mqtt.MqttDto;
import energy.eddie.api.agnostic.data.needs.AiidaDataNeedResult;
import energy.eddie.api.agnostic.data.needs.DataNeedCalculationService;
import energy.eddie.api.agnostic.data.needs.DataNeedNotFoundResult;
import energy.eddie.api.agnostic.data.needs.DataNeedNotSupportedResult;
import energy.eddie.api.agnostic.process.model.PermissionStateTransitionException;
import energy.eddie.api.cim.config.CommonInformationModelConfiguration;
import energy.eddie.cim.agnostic.PermissionCommand;
import energy.eddie.cim.agnostic.PermissionProcessStatus;
import energy.eddie.cim.v1_12.StandardStatusTypeList;
import energy.eddie.cim.v1_12.rpmd.RequestPermissionEnvelope;
import energy.eddie.dataneeds.exceptions.DataNeedNotFoundException;
import energy.eddie.dataneeds.exceptions.UnsupportedDataNeedException;
import energy.eddie.dataneeds.needs.DataNeed;
import energy.eddie.dataneeds.needs.aiida.AiidaDataNeed;
import energy.eddie.dataneeds.needs.aiida.InboundAiidaDataNeed;
import energy.eddie.dataneeds.services.DataNeedsService;
import energy.eddie.regionconnector.aiida.AiidaRegionConnectorMetadata;
import energy.eddie.regionconnector.aiida.dtos.PermissionDetailsDto;
import energy.eddie.regionconnector.aiida.dtos.PermissionRequestForCreation;
import energy.eddie.regionconnector.aiida.exceptions.CredentialsAlreadyExistException;
import energy.eddie.regionconnector.aiida.exceptions.DataNeedMalformedException;
import energy.eddie.regionconnector.aiida.permission.request.AiidaPermissionRequest;
import energy.eddie.regionconnector.aiida.permission.request.events.*;
import energy.eddie.regionconnector.aiida.permission.request.persistence.AiidaPermissionRequestViewRepository;
import energy.eddie.regionconnector.shared.event.sourcing.Outbox;
import energy.eddie.regionconnector.shared.exceptions.JwtCreationFailedException;
import energy.eddie.regionconnector.shared.exceptions.PermissionNotFoundException;
import energy.eddie.regionconnector.shared.security.JwtUtil;
import jakarta.annotation.Nullable;
import jakarta.transaction.Transactional;
import org.eclipse.paho.mqttv5.common.MqttException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Sinks;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static energy.eddie.cim.agnostic.PermissionProcessStatus.*;
import static energy.eddie.regionconnector.aiida.AiidaRegionConnectorMetadata.REGION_CONNECTOR_ID;
import static energy.eddie.regionconnector.aiida.web.PermissionRequestController.PATH_HANDSHAKE_PERMISSION_REQUEST;
import static energy.eddie.regionconnector.shared.utils.CommonPaths.ALL_REGION_CONNECTORS_BASE_URL_PATH;

@Service
public class AiidaPermissionService {
    private static final Logger LOGGER = LoggerFactory.getLogger(AiidaPermissionService.class);
    private final Outbox outbox;
    private final DataNeedsService dataNeedsService;
    private final MqttService mqttService;
    private final AiidaPermissionRequestViewRepository viewRepository;
    private final DataNeedCalculationService calculationService;
    private final UUID eddieId;
    private final JwtUtil jwtUtil;
    private final String eddiePublicUrl;
    private final CommonInformationModelConfiguration cimConfig;

    @SuppressWarnings("SpringJavaInjectionPointsAutowiringInspection") // Injected via parent app context
    public AiidaPermissionService(
            Outbox outbox,
            DataNeedsService dataNeedsService,
            MqttService mqttService,
            AiidaPermissionRequestViewRepository viewRepository,
            DataNeedCalculationService calculationService,
            Sinks.Many<RequestPermissionEnvelope> statusSink,
            ApplicationContext applicationContext,
            JwtUtil jwtUtil,
            @Value("${eddie.public.url}") String eddiePublicUrl,
            CommonInformationModelConfiguration cimConfig
    ) {
        this.outbox = outbox;
        this.dataNeedsService = dataNeedsService;
        this.mqttService = mqttService;
        this.viewRepository = viewRepository;
        this.calculationService = calculationService;
        statusSink.asFlux().subscribe(this::statusChangedExternally);
        this.eddieId = applicationContext.getBean(ApplicationInformationAware.BEAN_NAME, UUID.class);
        this.jwtUtil = jwtUtil;
        this.eddiePublicUrl = eddiePublicUrl;
        this.cimConfig = cimConfig;
    }

    @Transactional
    public void subscribeToAllActivePermissionTopics() {
        var activePermissions = viewRepository.findActivePermissionRequests();
        LOGGER.info("Found {} active permissions on startup", activePermissions.size());

        for (var permission : activePermissions) {
            subscribeToPermissionTopics(permission.permissionId());
        }
    }

    /**
     * Applies a status change that happened on the AIIDA side. AIIDA only sends {@link StandardStatusTypeList#WITHDRAWN}
     * (revoked), {@link StandardStatusTypeList#DEACTIVATION} (externally terminated) and
     * {@link StandardStatusTypeList#CONFIRMED} (fulfilled).
     */
    public void statusChangedExternally(RequestPermissionEnvelope permissionMarketDocument) {
        try {
            var permissionId = permissionMarketDocument.getMessageDocumentHeader()
                                                       .getMetaInformation()
                                                       .getRequestPermissionId();
            var status = StandardStatusTypeList.fromValue(permissionMarketDocument.getMarketDocument()
                                                                                  .getRequestPermission()
                                                                                  .getMktActivityRecords()
                                                                                  .getFirst()
                                                                                  .getStatus());

            switch (status) {
                case WITHDRAWN -> revokePermission(permissionId);
                case DEACTIVATION -> externallyTerminatePermission(permissionId);
                case CONFIRMED -> fulfillPermission(permissionId);
                default -> LOGGER.warn("Received unsupported external status {} for permission {}",
                                       status,
                                       permissionId);
            }
        } catch (RuntimeException exception) {
            LOGGER.warn("Cannot process permission market document received from AIIDA", exception);
        }
    }

    public AiidaPermissionRequestsDto createValidateAndSendPermissionRequests(
            PermissionRequestForCreation forCreation
    ) throws DataNeedNotFoundException, UnsupportedDataNeedException, DataNeedMalformedException, JwtCreationFailedException {
        var permissionIds = new ArrayList<UUID>();
        for (var dataNeedId : forCreation.dataNeedIds()) {
            var permissionId = createValidateAndSendPermissionRequest(
                    forCreation.connectionId(),
                    dataNeedId,
                    forCreation.meterId(),
                    forCreation.minLimitKw(),
                    forCreation.maxLimitKw()
            );
            permissionIds.add(permissionId);
        }

        var accessToken = createAccessToken(permissionIds);

        var handshakeUrlTemplate = eddiePublicUrl
                                   + "/" + ALL_REGION_CONNECTORS_BASE_URL_PATH
                                   + "/" + REGION_CONNECTOR_ID
                                   + PATH_HANDSHAKE_PERMISSION_REQUEST;

        return new AiidaPermissionRequestsDto(eddieId, permissionIds, handshakeUrlTemplate, accessToken);
    }

    public void unableToFulfillPermission(
            String permissionId,
            UUID aiidaId,
            @Nullable String reason
    ) throws PermissionNotFoundException, PermissionStateTransitionException {
        checkIfPermissionHasValidStatus(permissionId, SENT_TO_PERMISSION_ADMINISTRATOR, UNFULFILLABLE);

        outbox.commit(new AiidaStatusUpdateEvent(permissionId, UNFULFILLABLE, aiidaId, reason));
    }

    public void rejectPermission(
            String permissionId,
            UUID aiidaId,
            @Nullable String reason
    ) throws PermissionNotFoundException, PermissionStateTransitionException {
        checkIfPermissionHasValidStatus(permissionId, SENT_TO_PERMISSION_ADMINISTRATOR, REJECTED);

        outbox.commit(new AiidaStatusUpdateEvent(permissionId, REJECTED, aiidaId, reason));
    }

    public MqttDto acceptPermission(
            String permissionId,
            UUID aiidaId
    ) throws CredentialsAlreadyExistException, PermissionNotFoundException, PermissionStateTransitionException, DataNeedNotFoundException {
        checkIfPermissionHasValidStatus(permissionId, SENT_TO_PERMISSION_ADMINISTRATOR, ACCEPTED);

        outbox.commit(new AiidaIdReceivedEvent(permissionId, ACCEPTED, aiidaId));

        var permissionDetails = detailsForPermission(permissionId);
        var dataNeed = (AiidaDataNeed) permissionDetails.dataNeed();
        var mqttDto = mqttService.createCredentialsAndAclForPermission(permissionId,
                                                                       dataNeed instanceof InboundAiidaDataNeed,
                                                                       dataNeed.acknowledgementRequired());
        outbox.commit(new MqttCredentialsCreatedEvent(permissionId));
        subscribeToPermissionTopics(permissionId);

        return mqttDto;
    }

    public void revokePermission(String permissionId) {
        try {
            checkIfPermissionHasValidStatus(permissionId, ACCEPTED, REVOKED);
            mqttService.deleteAclsForPermission(permissionId);
            outbox.commit(new SimpleEvent(permissionId, REVOKED));
        } catch (PermissionNotFoundException e) {
            LOGGER.error("Permission with permission id {} not found", permissionId);
        } catch (PermissionStateTransitionException e) {
            LOGGER.error("Permission with permission id {} could not be revoked", permissionId);
        }
    }

    public void terminatePermission(String permissionId) {
        try {
            checkIfPermissionHasValidStatus(permissionId, ACCEPTED, TERMINATED);

            var command = new PermissionCommand.Terminate(REGION_CONNECTOR_ID, UUID.fromString(permissionId));
            mqttService.publishPermissionCommand(command);

            outbox.commit(new SimpleEvent(permissionId, TERMINATED));
            outbox.commit(new SimpleEvent(permissionId, REQUIRES_EXTERNAL_TERMINATION));
        } catch (Exception e) {
            outbox.commit(new FailedToTerminateEvent(permissionId, e.getMessage()));
            LOGGER.warn("Cannot terminate permission {}", permissionId, e);
        }
    }

    public void externallyTerminatePermission(String permissionId) {
        try {
            checkIfPermissionHasValidStatus(permissionId, REQUIRES_EXTERNAL_TERMINATION, EXTERNALLY_TERMINATED);
            mqttService.deleteAclsForPermission(permissionId);
            outbox.commit(new SimpleEvent(permissionId, EXTERNALLY_TERMINATED));
        } catch (Exception e) {
            LOGGER.warn("Cannot externally terminate permission {}", permissionId, e);
        }
    }

    public void fulfillPermission(String permissionId) {
        try {
            checkIfPermissionHasValidStatus(permissionId, ACCEPTED, FULFILLED);
            mqttService.deleteAclsForPermission(permissionId);
            outbox.commit(new SimpleEvent(permissionId, FULFILLED));
        } catch (Exception e) {
            LOGGER.warn("Cannot fulfill permission {}", permissionId, e);
        }
    }

    /**
     * Returns a wrapper containing the {@link AiidaPermissionRequest} and its associated {@link DataNeed}.
     *
     * @throws PermissionNotFoundException If there is no permission with the specified ID saved in the DB.
     * @throws DataNeedNotFoundException   If the data need referenced in the permission request cannot be found in the
     *                                     DB.
     */
    public PermissionDetailsDto detailsForPermission(String permissionId) throws PermissionNotFoundException, DataNeedNotFoundException {
        AiidaPermissionRequest request = viewRepository.findByPermissionId(permissionId)
                                                       .orElseThrow(() -> new PermissionNotFoundException(permissionId));

        DataNeed dataNeed = dataNeedsService.findById(request.dataNeedId())
                                            .orElseThrow(() -> new DataNeedNotFoundException(request.dataNeedId()));

        return new PermissionDetailsDto(eddieId,
                                        request,
                                        dataNeed,
                                        cimConfig.eligiblePartyNationalCodingScheme().value());
    }

    private UUID createValidateAndSendPermissionRequest(
            String connectionId,
            String dataNeedId,
            @Nullable String meterId,
            @Nullable BigDecimal minLimitKw,
            @Nullable BigDecimal maxLimitKw
    ) throws DataNeedNotFoundException, UnsupportedDataNeedException, DataNeedMalformedException {
        var permissionId = UUID.randomUUID().toString();
        LOGGER.info("Creating new permission request with ID {}", permissionId);
        var res = calculationService.calculate(dataNeedId);
        return switch (res) {
            case DataNeedNotFoundResult ignored -> throw new DataNeedNotFoundException(dataNeedId);
            case DataNeedNotSupportedResult(String message) -> throw new UnsupportedDataNeedException(
                    AiidaRegionConnectorMetadata.REGION_CONNECTOR_ID,
                    dataNeedId,
                    message);
            case AiidaDataNeedResult aiidaResult -> {
                var createdEvent = new CreatedEvent(permissionId,
                                                    connectionId,
                                                    dataNeedId,
                                                    meterId,
                                                    minLimitKw,
                                                    maxLimitKw,
                                                    aiidaResult.energyTimeframe().start(),
                                                    aiidaResult.energyTimeframe().end());
                outbox.commit(createdEvent);

                if (isInvalidPermissionRequest(aiidaResult)) {
                    outbox.commit(new SimpleEvent(permissionId, MALFORMED));
                    throw new DataNeedMalformedException(dataNeedId, "Data need does not support all required schemas");
                }

                if ((minLimitKw != null || maxLimitKw != null) && !aiidaResult.dataNeed().supportsConnectionLimits()) {
                    outbox.commit(new SimpleEvent(permissionId, MALFORMED));
                    throw new DataNeedMalformedException(dataNeedId,
                                                         "Default connection limits can only be set for inbound data needs with schema " + AiidaSchema.MIN_MAX_ENVELOPE_CIM_V1_12);
                }

                outbox.commit(new SimpleEvent(permissionId, VALIDATED));
                // we consider displaying the QR code to the user as SENT_TO_PERMISSION_ADMINISTRATOR for AIIDA
                outbox.commit(new SimpleEvent(permissionId, SENT_TO_PERMISSION_ADMINISTRATOR));
                yield UUID.fromString(permissionId);
            }
            default -> throw new UnsupportedDataNeedException(
                    AiidaRegionConnectorMetadata.REGION_CONNECTOR_ID,
                    dataNeedId,
                    "Data need not supported");
        };
    }

    private boolean isInvalidPermissionRequest(AiidaDataNeedResult aiidaResult) {
        return !aiidaResult.supportsAllSchemas();
    }

    private String createAccessToken(List<UUID> permissionIds) throws JwtCreationFailedException {
        var permissionIdsArray = permissionIds.stream()
                                              .map(UUID::toString)
                                              .toArray(String[]::new);

        return jwtUtil.createJwt(REGION_CONNECTOR_ID, permissionIdsArray);
    }

    private void checkIfPermissionHasValidStatus(
            String permissionId,
            PermissionProcessStatus requiredStatus,
            PermissionProcessStatus desiredNextStatus
    ) throws PermissionNotFoundException, PermissionStateTransitionException {
        Optional<AiidaPermissionRequest> optional = viewRepository.findById(permissionId);
        if (optional.isEmpty()) {
            throw new PermissionNotFoundException(permissionId);
        }
        var request = optional.get();
        LOGGER.atInfo()
              .addArgument(request::permissionId)
              .addArgument(requiredStatus)
              .addArgument(desiredNextStatus)
              .log("Got request check if permission {} is in status {} before transitioning it to status {}");
        // check if in valid previous state because we are reacting to an external event
        if (request.status() != requiredStatus) {
            throw new PermissionStateTransitionException(permissionId,
                                                         desiredNextStatus,
                                                         requiredStatus,
                                                         request.status());
        }
    }

    private void subscribeToPermissionTopics(String permissionId) {
        try {
            mqttService.subscribeToOutboundDataTopic(permissionId);
            mqttService.subscribeToAcknowledgementTopic(permissionId);
            mqttService.subscribeToStatusTopic(permissionId);
        } catch (MqttException e) {
            LOGGER.error("Something went wrong when subscribing to a topic for permission {}",
                         permissionId,
                         e);
        }
    }
}
