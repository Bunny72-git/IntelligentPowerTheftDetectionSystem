package com.example.powerdetection;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiIntegrationTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void registeredUserCannotAccessAdminEndpointsAndOnlySeesOwnedConsumers() throws Exception {
        String email = "consumer-" + UUID.randomUUID() + "@test.local";
        register(email, "RegularUserPassword123");
        String userToken = login(email, "RegularUserPassword123");
        String adminToken = login("admin@test.local", "TestAdminPassword123");
        String meterNumber = "USR-" + UUID.randomUUID();

        mockMvc.perform(get("/api/consumers").header("Authorization", bearer(userToken)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/dashboard").header("Authorization", bearer(userToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalConsumers").value(0));

        mockMvc.perform(post("/api/consumers")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"My assigned meter","address":"10 Main Street",
                                 "meterNumber":"%s","ownerEmail":"%s"}
                                """.formatted(meterNumber, email)))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/dashboard").header("Authorization", bearer(userToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalConsumers").value(1));
    }

    @Test
    void adminCanRecordSimulatedAnomalyReviewAlertAndRunDailyReport() throws Exception {
        String adminToken = login("admin@test.local", "TestAdminPassword123");
        String meterNumber = "ADM-" + UUID.randomUUID();
        MvcResult consumerResult = mockMvc.perform(post("/api/consumers")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Reading Test","address":"20 Grid Avenue","meterNumber":"%s"}
                                """.formatted(meterNumber)))
                .andExpect(status().isCreated())
                .andReturn();
        long consumerId = objectMapper.readTree(consumerResult.getResponse().getContentAsString())
                .get("id").asLong();

        mockMvc.perform(post("/api/readings")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"consumerId":%d,"consumptionKwh":10,"source":"MANUAL"}
                                """.formatted(consumerId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.detectionStatus").value("NORMAL"));

        mockMvc.perform(post("/api/readings/simulate")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"consumerId":%d,"count":6,"includeAnomaly":true}
                                """.formatted(consumerId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(6))
                .andExpect(jsonPath("$[5].source").value("SIMULATED"))
                .andExpect(jsonPath("$[5].detectionStatus").value("SUSPICIOUS"));

        MvcResult alertsResult = mockMvc.perform(get("/api/alerts")
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andReturn();
        long alertId = objectMapper.readTree(alertsResult.getResponse().getContentAsString())
                .get(0).get("id").asLong();

        mockMvc.perform(patch("/api/alerts/{id}/review", alertId)
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reviewed").value(true));

        mockMvc.perform(get("/api/reports/daily")
                        .param("date", LocalDate.now(ZoneOffset.UTC).toString())
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.consumers.length()").value(1))
                .andExpect(jsonPath("$.suspiciousReadings.length()").value(1));
    }

    @Test
    void rejectsInvalidInputAndReturnsUnauthorizedForIncorrectCredentials() throws Exception {
        mockMvc.perform(get("/api/dashboard"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value(
                        "Authentication required. Sign in and provide a bearer token."));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"not-an-email","password":"short"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors").exists());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"admin@test.local","password":"IncorrectPassword123"}
                                """))
                .andExpect(status().isUnauthorized());

        String adminToken = login("admin@test.local", "TestAdminPassword123");
        mockMvc.perform(get("/api/reports/monthly")
                                .param("year", "2026")
                                .param("month", "13")
                                .header("Authorization", bearer(adminToken)))
                .andExpect(status().isBadRequest());
    }

    private void register(String email, String password) throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("email", email, "password", password))))
                .andExpect(status().isCreated());
    }

    private String login(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("email", email, "password", password))))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        return response.get("accessToken").asText();
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
