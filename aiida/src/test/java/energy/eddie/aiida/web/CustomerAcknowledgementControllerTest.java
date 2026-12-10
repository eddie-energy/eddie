// SPDX-FileCopyrightText: 2026 The EDDIE Developers <eddie.developers@fh-hagenberg.at>
// SPDX-License-Identifier: Apache-2.0

package energy.eddie.aiida.web;

import energy.eddie.aiida.dtos.acknowledgement.CustomerAcknowledgementDto;
import energy.eddie.aiida.models.datasource.mqtt.inbound.InboundProvisioningType;
import energy.eddie.aiida.services.CustomerAcknowledgementService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.security.autoconfigure.SecurityAutoConfiguration;
import org.springframework.boot.security.oauth2.client.autoconfigure.OAuth2ClientAutoConfiguration;
import org.springframework.boot.security.oauth2.server.resource.autoconfigure.OAuth2ResourceServerAutoConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
        controllers = CustomerAcknowledgementController.class,
        excludeAutoConfiguration = {SecurityAutoConfiguration.class, OAuth2ClientAutoConfiguration.class, OAuth2ResourceServerAutoConfiguration.class}
)
@AutoConfigureMockMvc(addFilters = false)
class CustomerAcknowledgementControllerTest {
    private static final UUID PERMISSION_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private CustomerAcknowledgementService acknowledgementService;

    @Test
    void acknowledge_withBearerKey_delegatesToSharedService() throws Exception {
        var body = """
                {
                  "permissionId": "%s",
                  "documentId": "document-1",
                  "revisionNumber": 2,
                  "status": "ACCEPTED"
                }
                """.formatted(PERMISSION_ID);

        mockMvc.perform(post("/inbound/{permissionId}/acknowledgement", PERMISSION_ID)
                                .header("X-API-Key", "key")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(body))
               .andExpect(status().isNoContent());

        verify(acknowledgementService).acknowledgeFromRest(
                org.mockito.ArgumentMatchers.eq(PERMISSION_ID),
                org.mockito.ArgumentMatchers.eq("key"),
                org.mockito.ArgumentMatchers.eq(InboundProvisioningType.REST_BEARER),
                org.mockito.ArgumentMatchers.any(CustomerAcknowledgementDto.class)
        );
    }

    @Test
    void acknowledge_withoutApiKey_isUnauthorized() throws Exception {
        mockMvc.perform(post("/inbound/{permissionId}/acknowledgement", PERMISSION_ID)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                                 {
                                                   "permissionId": "00000000-0000-0000-0000-000000000001",
                                                   "documentId": "document-1",
                                                   "revisionNumber": 2,
                                                   "status": "REJECTED"
                                                 }
                                                 """))
               .andExpect(status().isUnauthorized());
    }

    @Test
    void acknowledge_withQueryKey_usesApiTokenProvisioning() throws Exception {
        mockMvc.perform(post("/inbound/{permissionId}/acknowledgement", PERMISSION_ID)
                                .queryParam("apiKey", "key")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(validBody()))
               .andExpect(status().isNoContent());

        verify(acknowledgementService).acknowledgeFromRest(
                org.mockito.ArgumentMatchers.eq(PERMISSION_ID),
                org.mockito.ArgumentMatchers.eq("key"),
                org.mockito.ArgumentMatchers.eq(InboundProvisioningType.REST_API_TOKEN),
                org.mockito.ArgumentMatchers.any(CustomerAcknowledgementDto.class)
        );
    }

    @Test
    void acknowledge_withInvalidDocument_isRejectedBeforeService() throws Exception {
        mockMvc.perform(post("/inbound/{permissionId}/acknowledgement", PERMISSION_ID)
                                .header("X-API-Key", "key")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                                 {
                                                   "permissionId": "%s",
                                                   "documentId": "",
                                                   "revisionNumber": 0,
                                                   "status": "ACCEPTED"
                                                 }
                                                 """.formatted(PERMISSION_ID)))
               .andExpect(status().isBadRequest());

        verifyNoInteractions(acknowledgementService);
    }

    private String validBody() {
        return """
                {
                  "permissionId": "%s",
                  "documentId": "document-1",
                  "revisionNumber": 2,
                  "status": "ACCEPTED"
                }
                """.formatted(PERMISSION_ID);
    }
}
