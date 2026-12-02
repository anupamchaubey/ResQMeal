package com.resqmeal;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.resqmeal.dto.AuthDtos;
import com.resqmeal.dto.BatchDtos;
import com.resqmeal.dto.RouteDtos;
import com.resqmeal.dto.TelemetryDtos;
import com.resqmeal.enums.FoodCategory;
import com.resqmeal.enums.UserRole;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ResQMealWorkflowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void fullFiveStageRedistributionLifecycleAndSecurityChecks() throws Exception {
        // 1. Unauthenticated request to protected endpoint returns 401
        mockMvc.perform(get("/api/v1/batches/donor/my"))
                .andExpect(status().isUnauthorized());

        // 2. Register Donor (without waiver initially), NGO, and Courier
        String donorToken = registerAndGetToken(AuthDtos.RegisterRequest.builder()
                .email("it-donor@resqmeal.org")
                .password("TestPass123")
                .fullName("IT Donor")
                .role(UserRole.DONOR)
                .organizationName("IT Grand Hotel")
                .latitude(28.4744)
                .longitude(77.5040)
                .waiverAccepted(false)
                .build());

        String ngoToken = registerAndGetToken(AuthDtos.RegisterRequest.builder()
                .email("it-ngo@resqmeal.org")
                .password("TestPass123")
                .fullName("IT Shelter")
                .role(UserRole.NGO)
                .organizationName("IT Hope Shelter")
                .latitude(28.4810)
                .longitude(77.5210)
                .coldStorageCapacityKg(300.0)
                .excludedAllergens("peanuts")
                .build());

        String courierToken = registerAndGetToken(AuthDtos.RegisterRequest.builder()
                .email("it-courier@resqmeal.org")
                .password("TestPass123")
                .fullName("IT Courier")
                .role(UserRole.COURIER)
                .vehicleCode("IT-EV-01")
                .payloadCapacityKg(200.0)
                .latitude(28.4720)
                .longitude(77.5080)
                .build());

        // 3. Donor cannot log batch without Good Samaritan waiver
        BatchDtos.CreateBatchRequest freshReq = BatchDtos.CreateBatchRequest.builder()
                .title("Chilled Paneer Curry Trays")
                .foodCategory(FoodCategory.COOKED_MEALS)
                .massKg(20.0)
                .allergens("dairy")
                .prepTimestamp(Instant.now().minus(30, ChronoUnit.MINUTES))
                .temperatureC(3.8)
                .humidityPct(52.0)
                .nh3Ppm(1.8)
                .ch4Ppm(2.5)
                .build();

        mockMvc.perform(post("/api/v1/batches")
                        .header("Authorization", "Bearer " + donorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(freshReq)))
                .andExpect(status().isBadRequest());

        // Accept waiver
        mockMvc.perform(post("/api/v1/auth/donor/waiver")
                        .header("Authorization", "Bearer " + donorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.waiverAccepted").value(true));

        // 4. Stage 1 & 2: Log fresh batch -> AVAILABLE_FOR_CLAIM + NGO match created
        MvcResult batchResult = mockMvc.perform(post("/api/v1/batches")
                        .header("Authorization", "Bearer " + donorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(freshReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("AVAILABLE_FOR_CLAIM"))
                .andExpect(jsonPath("$.freshnessTier").value("FRESH"))
                .andExpect(jsonPath("$.matches", hasSize(greaterThanOrEqualTo(1))))
                .andReturn();

        JsonNode batchJson = objectMapper.readTree(batchResult.getResponse().getContentAsString());
        long batchId = batchJson.get("id").asLong();
        String qrToken = batchJson.get("qrToken").asText();

        // Also test unsafe batch diversion to biowaste
        BatchDtos.CreateBatchRequest unsafeReq = BatchDtos.CreateBatchRequest.builder()
                .title("Spoiled Unchilled Fish")
                .foodCategory(FoodCategory.MEAT_POULTRY)
                .massKg(5.0)
                .prepTimestamp(Instant.now().minus(6, ChronoUnit.HOURS))
                .temperatureC(25.0)
                .humidityPct(75.0)
                .nh3Ppm(26.0)
                .ch4Ppm(32.0)
                .build();

        mockMvc.perform(post("/api/v1/batches")
                        .header("Authorization", "Bearer " + donorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(unsafeReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DIVERTED_BIOWASTE"));

        // 5. RBAC check: Donor cannot claim an NGO batch (403 Forbidden)
        mockMvc.perform(post("/api/v1/batches/" + batchId + "/claim")
                        .header("Authorization", "Bearer " + donorToken))
                .andExpect(status().isForbidden());

        // 6. Stage 3: NGO claims batch -> CLAIMED + VRPTW route generated
        mockMvc.perform(post("/api/v1/batches/" + batchId + "/claim")
                        .header("Authorization", "Bearer " + ngoToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLAIMED"));

        // Duplicate claim returns 409 Conflict
        mockMvc.perform(post("/api/v1/batches/" + batchId + "/claim")
                        .header("Authorization", "Bearer " + ngoToken))
                .andExpect(status().isConflict());

        // 7. Stage 4 & 5: Courier fetches route, scans QR at pickup & dropoff
        MvcResult routeResult = mockMvc.perform(get("/api/v1/courier/routes/my")
                        .header("Authorization", "Bearer " + courierToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].stops", hasSize(2)))
                .andReturn();

        JsonNode routeNode = objectMapper.readTree(routeResult.getResponse().getContentAsString()).get(0);
        long routeId = routeNode.get("id").asLong();
        long pickupStopId = routeNode.get("stops").get(0).get("id").asLong();
        long dropoffStopId = routeNode.get("stops").get(1).get("id").asLong();

        // Cooler telemetry check
        TelemetryDtos.CoolerTelemetryRequest coolerReq = TelemetryDtos.CoolerTelemetryRequest.builder()
                .routeId(routeId)
                .temperatureC(3.5)
                .humidityPct(50.0)
                .build();
        mockMvc.perform(post("/api/v1/telemetry/cooler")
                        .header("Authorization", "Bearer " + courierToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(coolerReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.thermalBreach").value(false));

        // Wrong QR token rejected
        mockMvc.perform(post("/api/v1/courier/stops/" + pickupStopId + "/verify-qr")
                        .header("Authorization", "Bearer " + courierToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RouteDtos.QrCustodyScanRequest("WRONG-QR", null))))
                .andExpect(status().isBadRequest());

        // Correct QR pickup scan
        mockMvc.perform(post("/api/v1/courier/stops/" + pickupStopId + "/verify-qr")
                        .header("Authorization", "Bearer " + courierToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RouteDtos.QrCustodyScanRequest(qrToken, null))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        // Correct QR dropoff scan -> COMPLETED + DELIVERED + TaxReceipt issued
        mockMvc.perform(post("/api/v1/courier/stops/" + dropoffStopId + "/verify-qr")
                        .header("Authorization", "Bearer " + courierToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RouteDtos.QrCustodyScanRequest(qrToken, 20.0))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        // 8. Stage 5: NGO submits quality feedback
        BatchDtos.DeliveryFeedbackRequest feedbackReq = BatchDtos.DeliveryFeedbackRequest.builder()
                .qualityRating(5)
                .accepted(true)
                .notes("Fresh and properly chilled")
                .build();
        mockMvc.perform(post("/api/v1/batches/" + batchId + "/feedback")
                        .header("Authorization", "Bearer " + ngoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(feedbackReq)))
                .andExpect(status().isOk());

        // Donor receives auto-issued tax receipt
        mockMvc.perform(get("/api/v1/batches/donor/receipts")
                        .header("Authorization", "Bearer " + donorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].deliveredMassKg").value(20.0));

        // Public anonymized KPIs reflect the rescue
        mockMvc.perform(get("/api/v1/kpi/public"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalBatchesDelivered").value(1))
                .andExpect(jsonPath("$.totalDeliveredMassKg").value(20.0))
                .andExpect(jsonPath("$.foodRecoveryRatePct").value(80.0));
    }

    private String registerAndGetToken(AuthDtos.RegisterRequest req) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("token").asText();
    }
}
