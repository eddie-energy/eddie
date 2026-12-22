// SPDX-FileCopyrightText: 2024-2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.aiida.web;

import energy.eddie.aiida.dtos.datasource.DataSourceDto;
import energy.eddie.aiida.dtos.datasource.DataSourceSecretsDto;
import energy.eddie.aiida.dtos.datasource.DataSourceTypeDto;
import energy.eddie.aiida.errors.SecretStoringException;
import energy.eddie.aiida.errors.auth.InvalidUserException;
import energy.eddie.aiida.errors.datasource.DataSourceNotFoundException;
import energy.eddie.aiida.errors.datasource.DataSourceSecretGenerationNotSupportedException;
import energy.eddie.aiida.errors.datasource.InboundDataSourceDeletionNotAllowedException;
import energy.eddie.aiida.errors.datasource.modbus.ModbusConnectionException;
import energy.eddie.aiida.errors.datasource.mqtt.it.SinapsiAlfaEmptyConfigException;
import energy.eddie.aiida.models.datasource.DataSource;
import energy.eddie.aiida.models.datasource.DataSourceIcon;
import energy.eddie.aiida.models.datasource.DataSourceType;
import energy.eddie.aiida.models.datasource.mqtt.inbound.InboundDataSource;
import energy.eddie.aiida.services.DataSourceService;
import energy.eddie.aiida.services.PermissionService;
import energy.eddie.api.agnostic.EddieApiError;
import energy.eddie.api.agnostic.aiida.AiidaAsset;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/datasources")
@Tag(name = "Data Source Controller")
public class DataSourceController {

    private static final Logger LOGGER = LoggerFactory.getLogger(DataSourceController.class);
    private final DataSourceService dataSourceService;
    private final PermissionService permissionService;

    @Autowired
    public DataSourceController(DataSourceService dataSourceService, PermissionService permissionService) {
        this.dataSourceService = dataSourceService;
        this.permissionService = permissionService;
    }

    @Operation(summary = "Get all outbound data source types", description = "Retrieve all available outbound data source types.",
            operationId = "getOutboundDataSourceTypes", tags = {"datasource"})
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Successful operation",
                    content = @Content(array = @ArraySchema(schema = @Schema(implementation = List.class))))
    })
    @GetMapping("/outbound/types")
    public List<DataSourceTypeDto> getOutboundDataSourceTypes() {
        return DataSourceType.outboundTypes().stream().map(dataSourceType -> new DataSourceTypeDto(
                dataSourceType.identifier(),
                dataSourceType.dataSourceName()
        )).toList();
    }

    @Operation(summary = "Get all assets", description = "Retrieve all assets.",
            operationId = "getAssets", tags = {"asset"})
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Successful operation",
                    content = @Content(array = @ArraySchema(schema = @Schema(implementation = Map.class))))
    })
    @GetMapping("/assets")
    public ResponseEntity<Map<String, AiidaAsset[]>> getAssets() {
        return ResponseEntity.ok(Map.of("assets", AiidaAsset.values()));
    }

    @Operation(summary = "Get all icons", description = "Retrieve all icons.",
            operationId = "getIcons", tags = {"icon"})
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Successful operation",
                    content = @Content(array = @ArraySchema(schema = @Schema(implementation = Map.class))))
    })
    @GetMapping("/icons")
    public ResponseEntity<Map<String, DataSourceIcon[]>> getIcons() {
        return ResponseEntity.ok(Map.of("icons", DataSourceIcon.values()));
    }

    @Operation(summary = "Get all outbound datasources", description = "Retrieve all outbound datasources.",
            operationId = "getAllOutboundDataSources", tags = {"datasource"})
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Successful operation",
                    content = @Content(array = @ArraySchema(schema = @Schema(implementation = DataSourceDto.class)))),
            @ApiResponse(responseCode = "401", description = "Unauthorized User",
                    content = @Content(schema = @Schema(implementation = EddieApiError.class)))
    })
    @GetMapping(path = "/outbound", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<DataSource>> getAllOutboundDataSources(
            @Parameter(description = "Filter data sources by physical meter ID")
            @RequestParam(required = false) String meterId) throws InvalidUserException {
        var dataSources = meterId != null
                ? dataSourceService.getOutboundDataSourcesByMeterId(meterId)
                : dataSourceService.getOutboundDataSources();

        return ResponseEntity.ok(dataSources);
    }

    @Operation(summary = "Add a new datasource", description = "Add a new datasource.",
            operationId = "addDatasource", tags = {"datasource"})
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Datasource created successfully",
                    content = @Content(schema = @Schema(implementation = DataSourceSecretsDto.class))),
            @ApiResponse(responseCode = "400", description = "Invalid input data",
                    content = @Content(schema = @Schema(implementation = String.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized User",
                    content = @Content(schema = @Schema(implementation = EddieApiError.class))),
            @ApiResponse(responseCode = "404", description = "Sinapsi Alfla configuration not found",
                    content = @Content(schema = @Schema(implementation = EddieApiError.class))),
            @ApiResponse(responseCode = "500", description = "Internal server error",
                    content = @Content(schema = @Schema(implementation = EddieApiError.class)))
    })
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<DataSourceSecretsDto> addDataSource(
            @RequestBody DataSourceDto dataSource
    ) throws InvalidUserException, ModbusConnectionException, SinapsiAlfaEmptyConfigException, SecretStoringException {
        LOGGER.info("Adding new datasource");

        if (dataSource.name() == null || dataSource.name().isEmpty() || dataSource.asset() == null) {
            return ResponseEntity.badRequest().build();
        }

        var dataSourceSecrets = dataSourceService.addDataSource(dataSource);

        return ResponseEntity.status(HttpStatus.CREATED).body(dataSourceSecrets);
    }

    @Operation(summary = "Delete a datasource", description = "Delete a datasource by ID. Inbound data sources cannot be deleted, they are removed when their permission ends.",
            operationId = "deleteDatasource", tags = {"datasource"})
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Datasource deleted successfully"),
            @ApiResponse(responseCode = "403", description = "Deleting an inbound data source is not allowed.",
                    content = @Content(schema = @Schema(implementation = EddieApiError.class))),
            @ApiResponse(responseCode = "404", description = "Datasource not found",
                    content = @Content(schema = @Schema(implementation = EddieApiError.class)))
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteDataSource(@PathVariable("id") UUID dataSourceId) throws DataSourceNotFoundException, InboundDataSourceDeletionNotAllowedException, InvalidUserException {
        LOGGER.info("Deleting datasource with ID: {}", dataSourceId);

        // an inbound permission cannot exist without its data source
        if (dataSourceService.dataSourceByIdOrThrow(dataSourceId) instanceof InboundDataSource) {
            throw new InboundDataSourceDeletionNotAllowedException(dataSourceId);
        }

        permissionService.revokePermissionsOfDataSource(dataSourceId);
        dataSourceService.deleteDataSource(dataSourceId);

        return ResponseEntity.ok().build();
    }

    @Operation(summary = "Update a datasource", description = "Update the details of a datasource by ID.",
            operationId = "updateDatasource", tags = {"datasource"})
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Datasource updated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid input data",
                    content = @Content(schema = @Schema(implementation = String.class))),
            @ApiResponse(responseCode = "404", description = "Datasource not found",
                    content = {@Content(mediaType = "application/json", schema = @Schema(implementation = EddieApiError.class))}),
            @ApiResponse(responseCode = "500", description = "Internal server error",
                    content = @Content(schema = @Schema(implementation = EddieApiError.class)))
    })
    @PatchMapping(value = "{id}", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<DataSource> updateDataSource(
            @PathVariable("id") UUID dataSourceId,
            @RequestBody DataSourceDto dataSource
    ) throws ModbusConnectionException, DataSourceNotFoundException, InvalidUserException {
        LOGGER.info("Updating datasource with ID: {} - {}", dataSourceId, dataSource);

        return ResponseEntity.ok(dataSourceService.updateDataSource(dataSource));
    }

    @Operation(summary = "Get datasource by ID", description = "Retrieve a datasource by its ID.",
            operationId = "getDatasourceById", tags = {"datasource"})
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Successful operation",
                    content = @Content(schema = @Schema(implementation = DataSourceDto.class))),
            @ApiResponse(responseCode = "404", description = "Datasource not found",
                    content = @Content(schema = @Schema(implementation = EddieApiError.class)))
    })
    @GetMapping("/{id}")
    public ResponseEntity<DataSource> getDataSourceById(@PathVariable("id") UUID dataSourceId) throws DataSourceNotFoundException, InvalidUserException {
        LOGGER.info("Fetching datasource with ID: {}", dataSourceId);

        return ResponseEntity.ok(dataSourceService.dataSourceByIdOrThrow(dataSourceId));
    }

    @Operation(summary = "Update enabled state of a datasource",
            description = "Toggle the enabled state of a datasource by ID.",
            operationId = "updateDatasourceEnabledState",
            tags = {"datasource"})
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Datasource enabled state updated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid input data",
                    content = @Content(schema = @Schema(implementation = String.class))),
            @ApiResponse(responseCode = "404", description = "Datasource not found", content = {@Content(mediaType = "application/json", schema = @Schema(implementation = EddieApiError.class))}),
    })
    @PatchMapping(value = "{id}/enabled", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> updateEnabledState(
            @PathVariable("id") UUID dataSourceId,
            @RequestBody Boolean enabled
    ) throws DataSourceNotFoundException, InvalidUserException {
        LOGGER.info("Updating enabled state of datasource with ID: {} - {}", dataSourceId, enabled);

        dataSourceService.updateEnabledState(dataSourceId, enabled);

        return ResponseEntity.ok().build();
    }

    @Operation(summary = "Regenerate secrets for a datasource",
            description = "Regenerate the secrets for a datasource by ID.",
            operationId = "regenerateDatasourceSecrets",
            tags = {"datasource"})
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Secrets regenerated successfully",
                    content = @Content(schema = @Schema(implementation = DataSourceSecretsDto.class))),
            @ApiResponse(responseCode = "403", description = "Regenerating secrets is not allowed for this data source.",
                    content = {@Content(mediaType = "application/json", schema = @Schema(implementation = EddieApiError.class))}),
            @ApiResponse(responseCode = "404", description = "Datasource not found",
                    content = {@Content(mediaType = "application/json", schema = @Schema(implementation = EddieApiError.class))}),
    })
    @PostMapping(value = "{id}/regenerate-secrets")
    public ResponseEntity<DataSourceSecretsDto> regenerateSecrets(@PathVariable("id") UUID dataSourceId) throws DataSourceNotFoundException, DataSourceSecretGenerationNotSupportedException, InvalidUserException {
        LOGGER.info("Regenerating secrets for datasource with ID: {}", dataSourceId);

        var dataSourceSecrets = dataSourceService.regenerateSecrets(dataSourceId);

        return ResponseEntity.ok().body(dataSourceSecrets);
    }
}
