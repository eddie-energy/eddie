// SPDX-FileCopyrightText: 2024-2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.aiida.dtos.permission;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import energy.eddie.cim.v1_12.StandardCodingSchemeTypeList;
import energy.eddie.dataneeds.needs.aiida.AiidaDataNeed;
import jakarta.annotation.Nullable;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;


@SuppressWarnings("NullAway")
public class PermissionDetailsDto {
    @JsonProperty(value = "permission_id")
    private UUID permissionId;
    @JsonProperty(value = "connection_id")
    private String connectionId;
    @JsonProperty(value = "meter_id")
    @Nullable
    private String meterId;
    @JsonProperty(value = "min_limit_kw")
    @Nullable
    private BigDecimal minLimitKw;
    @JsonProperty(value = "max_limit_kw")
    @Nullable
    private BigDecimal maxLimitKw;
    @JsonProperty(value = "start")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate start;
    @JsonProperty(value = "end")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate end;
    @JsonProperty(value = "data_need")
    private AiidaDataNeed dataNeed;
    private final StandardCodingSchemeTypeList codingScheme;

    /**
     * Fails the deserialization of the handshake response if EDDIE sends no or an invalid coding scheme.
     */
    @JsonCreator
    @SuppressWarnings("unused") // Used by Jackson, which unpacks the permission request
    private PermissionDetailsDto(@JsonProperty(value = "coding_scheme", required = true) String codingScheme) {
        this.codingScheme = StandardCodingSchemeTypeList.fromValue(codingScheme);
    }

    public UUID permissionId() {
        return permissionId;
    }

    public String connectionId() {
        return connectionId;
    }

    @Nullable
    public String meterId() {
        return meterId;
    }

    @Nullable
    public BigDecimal minLimitKw() {
        return minLimitKw;
    }

    @Nullable
    public BigDecimal maxLimitKw() {
        return maxLimitKw;
    }

    public LocalDate start() {
        return start;
    }

    public LocalDate end() {
        return end;
    }

    public AiidaDataNeed dataNeed() {
        return dataNeed;
    }

    /**
     * CIM coding scheme of the country the EDDIE framework is operated in.
     */
    public StandardCodingSchemeTypeList codingScheme() {
        return codingScheme;
    }

    @JsonProperty("permission_request")
    private void unpackPermissionRequest(Map<String, String> permissionRequest) {
        permissionId = UUID.fromString(permissionRequest.get("permission_id"));
        connectionId = permissionRequest.get("connection_id");
        meterId = permissionRequest.get("meter_id");

        var minLimitKwString = permissionRequest.get("min_limit_kw");
        if (minLimitKwString != null) {
            minLimitKw = new BigDecimal(minLimitKwString);
        }

        var maxLimitKwString = permissionRequest.get("max_limit_kw");
        if (maxLimitKwString != null) {
            maxLimitKw = new BigDecimal(maxLimitKwString);
        }

        start = LocalDate.parse(permissionRequest.get("start"));
        end = LocalDate.parse(permissionRequest.get("end"));
    }
}
