package app.roamhome;

import app.roamhome.security.TotpService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
class Milestone1VerificationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TotpService totpService;

    private String login(String email, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("accessToken").asText();
    }

    @Test
    void contactOtpVerificationAndKycWithRawIdProtectionAgainstLandlords() throws Exception {
        // 1. Register a brand-new tenant
        MvcResult reg = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "lerato.new@roamhome.app",
                                  "password": "Password123!",
                                  "fullName": "Lerato Khumalo",
                                  "phoneNumber": "+27825559900",
                                  "accountType": "TENANT"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        String tenantToken = objectMapper.readTree(reg.getResponse().getContentAsString()).get("accessToken").asText();

        // 2. Request & verify Mobile OTP
        MvcResult otpRes = mockMvc.perform(post("/api/v1/verification/contact/send-otp")
                        .header("Authorization", "Bearer " + tenantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"channel\":\"MOBILE\",\"destination\":\"+27825559900\"}"))
                .andExpect(status().isOk())
                .andReturn();
        String devOtp = objectMapper.readTree(otpRes.getResponse().getContentAsString()).get("devOtpPreview").asText();
        assertThat(devOtp).matches("\\d{6}");

        mockMvc.perform(post("/api/v1/verification/contact/verify-otp")
                        .header("Authorization", "Bearer " + tenantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"channel\":\"MOBILE\",\"code\":\"" + devOtp + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verified").value(true));

        // 3. Upload private SA Smart ID document
        MockMultipartFile idFile = new MockMultipartFile(
                "file", "sa-smart-id.png", "image/png", "mock-id-bytes".getBytes()
        );
        MvcResult uploadRes = mockMvc.perform(multipart("/api/v1/verification/evidence")
                        .file(idFile)
                        .param("category", "IDENTITY_KYC")
                        .header("Authorization", "Bearer " + tenantToken))
                .andExpect(status().isCreated())
                .andReturn();
        String evidenceId = objectMapper.readTree(uploadRes.getResponse().getContentAsString()).get("id").asText();

        // 4. Submit KYC case
        MvcResult kycRes = mockMvc.perform(post("/api/v1/verification/kyc")
                        .header("Authorization", "Bearer " + tenantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "documentType": "SA_SMART_ID",
                                  "selfieLivenessCompleted": true,
                                  "evidenceDocumentIds": ["%s"],
                                  "note": "First-time renter relocating to Cape Town"
                                }
                                """.formatted(evidenceId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.livenessStatus").value("PASSED"))
                .andReturn();
        String caseId = objectMapper.readTree(kycRes.getResponse().getContentAsString()).get("id").asText();

        // 5. CRITICAL POPIA CHECK: Landlord MUST receive 403 trying to view Tenant's raw ID document
        String landlordToken = login("naledi.landlord@roamhome.app", "RoamHome2026!");
        mockMvc.perform(get("/api/v1/verification/evidence/" + evidenceId + "/download")
                        .header("Authorization", "Bearer " + landlordToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("EVIDENCE_ACCESS_FORBIDDEN"));

        // 6. Verification Reviewer CAN inspect evidence & approve case
        String reviewerToken = login("reviewer@roamhome.app", "RoamHome2026!");
        mockMvc.perform(get("/api/v1/verification/evidence/" + evidenceId + "/download")
                        .header("Authorization", "Bearer " + reviewerToken))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/verification/review-queue/" + caseId + "/decide")
                        .header("Authorization", "Bearer " + reviewerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"APPROVE\",\"reviewerNote\":\"SA Smart ID & liveness verified.\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        // 7. Tenant profile now shows identityVerified = true and phoneVerified = true
        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + tenantToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.identityVerified").value(true))
                .andExpect(jsonPath("$.phoneVerified").value(true));
    }

    @Test
    void totpMfaEnrollmentAndConfirmationWorks() throws Exception {
        String reviewerToken = login("reviewer@roamhome.app", "RoamHome2026!");

        MvcResult enrollRes = mockMvc.perform(post("/api/v1/auth/mfa/enroll")
                        .header("Authorization", "Bearer " + reviewerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.otpAuthUri").exists())
                .andReturn();

        JsonNode json = objectMapper.readTree(enrollRes.getResponse().getContentAsString());
        String secret = json.get("secret").asText();
        String validCode = totpService.generateCurrentCode(secret);

        mockMvc.perform(post("/api/v1/auth/mfa/confirm")
                        .header("Authorization", "Bearer " + reviewerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"" + validCode + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mfaEnabled").value(true));
    }
}
