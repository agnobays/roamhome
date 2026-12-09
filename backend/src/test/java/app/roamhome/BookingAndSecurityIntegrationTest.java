package app.roamhome;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
class BookingAndSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String login(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("accessToken").asText();
    }

    @Test
    void serverEnforces14DayMinimumAndPreventsOverlappingConfirmedBookings() throws Exception {
        String tenantToken = login("thabo.tenant@roamhome.app", "RoamHome2026!");
        String landlordToken = login("naledi.landlord@roamhome.app", "RoamHome2026!");
        String propertyId = "eeeeeeee-eeee-eeee-eeee-eeeeeeeeeee1";

        // 1. 13-day booking must fail with 422 MINIMUM_STAY_VIOLATION
        mockMvc.perform(post("/api/v1/bookings")
                        .header("Authorization", "Bearer " + tenantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "propertyId": "%s",
                                  "checkInDate": "2027-01-10",
                                  "checkOutDate": "2027-01-23",
                                  "guestsCount": 1
                                }
                                """.formatted(propertyId)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("MINIMUM_STAY_VIOLATION"));

        // 2. Valid 14-day booking succeeds
        MvcResult created = mockMvc.perform(post("/api/v1/bookings")
                        .header("Authorization", "Bearer " + tenantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "propertyId": "%s",
                                  "checkInDate": "2027-01-10",
                                  "checkOutDate": "2027-01-24",
                                  "guestsCount": 1,
                                  "tenantNote": "Relocating to Cape Town for contract."
                                }
                                """.formatted(propertyId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.stayDays").value(14))
                .andExpect(jsonPath("$.status").value("AWAITING_LANDLORD"))
                .andReturn();

        String bookingId = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asText();

        // 3. Landlord accepts -> PAYMENT_PENDING_HOLD
        mockMvc.perform(post("/api/v1/bookings/" + bookingId + "/decision")
                        .header("Authorization", "Bearer " + landlordToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"ACCEPT\",\"note\":\"Welcome to Sea Point!\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAYMENT_PENDING_HOLD"));

        // 4. Tenant confirms payment -> CONFIRMED
        mockMvc.perform(post("/api/v1/bookings/" + bookingId + "/confirm-payment")
                        .header("Authorization", "Bearer " + tenantToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));

        // 5. Overlapping 14-day request must be rejected with 409 DATES_UNAVAILABLE
        mockMvc.perform(post("/api/v1/bookings")
                        .header("Authorization", "Bearer " + tenantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "propertyId": "%s",
                                  "checkInDate": "2027-01-20",
                                  "checkOutDate": "2027-02-05",
                                  "guestsCount": 1
                                }
                                """.formatted(propertyId)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DATES_UNAVAILABLE"));
    }

    @Test
    void rbacRestrictsAdminAndVerificationEndpointsOnServer() throws Exception {
        String tenantToken = login("thabo.tenant@roamhome.app", "RoamHome2026!");
        String adminToken = login("admin@roamhome.app", "RoamHome2026!");

        // Tenant forbidden from Admin audit log
        mockMvc.perform(get("/api/v1/admin/audit-events")
                        .header("Authorization", "Bearer " + tenantToken))
                .andExpect(status().isForbidden());

        // Admin allowed & compliance flag confirms wallet is disabled
        MvcResult configRes = mockMvc.perform(get("/api/v1/admin/config")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.minimumStayDays").value(14))
                .andExpect(jsonPath("$.customerWalletEnabled").value(false))
                .andReturn();
        assertThat(configRes.getResponse().getContentAsString()).contains("Africa/Johannesburg");
    }
}
