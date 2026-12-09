package app.roamhome;

import app.roamhome.payment.PaymentLedgerService;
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
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Full-stack end-to-end integration test exercising the real South African data/ seed
 * and every domain capability across Milestones 2, 3, 4, 5, and 6.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
class EndToEndMarketplaceLifecycleTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PaymentLedgerService paymentLedgerService;

    private String login(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString())
                .get("accessToken").asText();
    }

    @Test
    void realDataFolderLoadsAuthenticSouthAfricanMarketplaceCatalogAndReviews() throws Exception {
        // Active listings span Cape Town, Johannesburg, Pretoria, Durban, and Stellenbosch
        MvcResult propsRes = mockMvc.perform(get("/api/v1/properties"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("Referrer-Policy", "strict-origin-when-cross-origin"))
                .andReturn();

        JsonNode properties = objectMapper.readTree(propsRes.getResponse().getContentAsString());
        assertThat(properties.size()).isGreaterThanOrEqualTo(11);

        // City filtering works for Stellenbosch (new listing from data/properties.json)
        mockMvc.perform(get("/api/v1/properties").param("city", "Stellenbosch"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$[0].city").value("Stellenbosch"));

        // Public published property reviews are accessible without auth (loaded from data/reviews.json)
        mockMvc.perform(get("/api/v1/reviews/property/eeeeeeee-eeee-eeee-eeee-eeeeeeeeeee1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$[0].overallRating").value(5));

        // Seeded physical inspections exist for Sea Point loft
        mockMvc.perform(get("/api/v1/properties/eeeeeeee-eeee-eeee-eeee-eeeeeeeeeee1/inspections"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$[0].inspectionLevel").value("LEVEL2_PHYSICAL"));
    }

    @Test
    void fullEndToEndLifecycleAcrossMilestones2Through6() throws Exception {
        String tenantToken = login("kagiso.tenant@roamhome.app", "RoamHome2026!");
        String otherTenantToken = login("amira.tenant@roamhome.app", "RoamHome2026!");
        String landlordToken = login("pieter.landlord@roamhome.app", "RoamHome2026!");
        String reviewerToken = login("reviewer@roamhome.app", "RoamHome2026!");
        String opsToken = login("ops@roamhome.app", "RoamHome2026!");
        String adminToken = login("admin@roamhome.app", "RoamHome2026!");

        // =========================================================================
        // MILESTONE 2: Create Property, Level 1 vs Level 2 Inspections, Blocks & Favorites
        // =========================================================================
        MvcResult createdPropRes = mockMvc.perform(post("/api/v1/properties")
                        .header("Authorization", "Bearer " + landlordToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Newlands Forest Edge 1-Bed Retreat",
                                  "propertyType": "Apartment",
                                  "city": "Cape Town",
                                  "suburb": "Newlands",
                                  "fullAddress": "22 Kildare Road, Newlands, Cape Town, 7700",
                                  "description": "Leafy furnished apartment with lithium inverter and 100Mbps fibre.",
                                  "bedrooms": 1,
                                  "bathrooms": 1,
                                  "maxOccupancy": 2,
                                  "furnished": true,
                                  "amenities": ["Uncapped Fibre", "Inverter Backup", "Secure Parking"],
                                  "houseRules": "No smoking indoors. Minimum stay 14 consecutive days.",
                                  "photos": ["https://images.unsplash.com/photo-1502672260266-1c1ef2d93688?auto=format&fit=crop&w=1200&q=80"],
                                  "pricingMode": "HYBRID_14_DAY_BASE",
                                  "rate14DayCents": 700000,
                                  "extraDayRateCents": 48000,
                                  "monthlyTargetCents": 1400000,
                                  "cleaningFeeCents": 40000,
                                  "maxStayDays": 180
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.listingStatus").value("PENDING_APPROVAL"))
                .andExpect(jsonPath("$.propertyDetailsVerified").value(false))
                .andExpect(jsonPath("$.propertySafetyChecked").value(false))
                .andReturn();
        String propertyId = objectMapper.readTree(createdPropRes.getResponse().getContentAsString()).get("id").asText();

        // Level 1 Digital Inspection -> activates listing & grants Details Verified, NEVER Physical Safety
        mockMvc.perform(post("/api/v1/properties/" + propertyId + "/inspections")
                        .header("Authorization", "Bearer " + reviewerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "inspectionLevel": "LEVEL1_DIGITAL",
                                  "checklist": {"titleDeedMatched": true, "photosVerified": true},
                                  "outcome": "PASSED",
                                  "limitations": "Awaiting physical inspection"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.outcome").value("PASSED"));

        mockMvc.perform(get("/api/v1/properties/" + propertyId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.listingStatus").value("ACTIVE"))
                .andExpect(jsonPath("$.propertyDetailsVerified").value(true))
                .andExpect(jsonPath("$.propertySafetyChecked").value(false));

        // Level 2 Physical Safety Inspection -> grants Property Safety Checked
        mockMvc.perform(post("/api/v1/properties/" + propertyId + "/inspections")
                        .header("Authorization", "Bearer " + reviewerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "inspectionLevel": "LEVEL2_PHYSICAL",
                                  "checklist": {"locks": true, "smokeDetector": true, "electricalCoc": true},
                                  "outcome": "PASSED"
                                }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/properties/" + propertyId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.propertySafetyChecked").value(true));

        // Availability block prevents booking on blocked dates
        mockMvc.perform(post("/api/v1/properties/" + propertyId + "/availability-blocks")
                        .header("Authorization", "Bearer " + landlordToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "startDate": "2027-06-01",
                                  "endDate": "2027-06-15",
                                  "reason": "Owner maintenance window"
                                }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/bookings")
                        .header("Authorization", "Bearer " + tenantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "propertyId": "%s",
                                  "checkInDate": "2027-06-05",
                                  "checkOutDate": "2027-06-20",
                                  "guestsCount": 1
                                }
                                """.formatted(propertyId)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DATES_BLOCKED"));

        // Favorites toggle
        mockMvc.perform(post("/api/v1/properties/" + propertyId + "/favorite")
                        .header("Authorization", "Bearer " + tenantToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.saved").value(true));

        mockMvc.perform(get("/api/v1/properties/favorites/mine")
                        .header("Authorization", "Bearer " + tenantToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0]").value(propertyId));

        // =========================================================================
        // MILESTONE 3: 14+ Day Pricing Quote, Booking Lifecycle & Private Messaging
        // =========================================================================
        mockMvc.perform(post("/api/v1/pricing/quote")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "propertyId": "%s",
                                  "checkInDate": "2027-07-01",
                                  "checkOutDate": "2027-07-14"
                                }
                                """.formatted(propertyId)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("MINIMUM_STAY_VIOLATION"));

        mockMvc.perform(post("/api/v1/pricing/quote")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "propertyId": "%s",
                                  "checkInDate": "2027-07-01",
                                  "checkOutDate": "2027-07-22"
                                }
                                """.formatted(propertyId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stayDays").value(21))
                .andExpect(jsonPath("$.depositAmountCents").value(0));

        MvcResult bookingRes = mockMvc.perform(post("/api/v1/bookings")
                        .header("Authorization", "Bearer " + tenantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "propertyId": "%s",
                                  "checkInDate": "2027-07-01",
                                  "checkOutDate": "2027-07-22",
                                  "guestsCount": 1,
                                  "tenantNote": "3-week Cape Town engineering sprint."
                                }
                                """.formatted(propertyId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.stayDays").value(21))
                .andExpect(jsonPath("$.status").value("AWAITING_LANDLORD"))
                .andReturn();
        String bookingId = objectMapper.readTree(bookingRes.getResponse().getContentAsString()).get("id").asText();

        // Landlord requests more info -> private messaging works for participants & blocks 3rd parties
        mockMvc.perform(post("/api/v1/bookings/" + bookingId + "/decision")
                        .header("Authorization", "Bearer " + landlordToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"REQUEST_INFO\",\"note\":\"Please confirm arrival time.\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("MORE_INFO_REQUESTED"));

        mockMvc.perform(post("/api/v1/messages/booking/" + bookingId)
                        .header("Authorization", "Bearer " + tenantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"body\":\"Landing at Cape Town International at 14:00 SAST.\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/messages/booking/" + bookingId)
                        .header("Authorization", "Bearer " + otherTenantToken))
                .andExpect(status().isForbidden());

        // Landlord accepts -> PAYMENT_PENDING_HOLD
        mockMvc.perform(post("/api/v1/bookings/" + bookingId + "/decision")
                        .header("Authorization", "Bearer " + landlordToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"ACCEPT\",\"note\":\"Approved — looking forward to hosting you!\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAYMENT_PENDING_HOLD"));

        // =========================================================================
        // MILESTONE 4: Hosted SA PSP Checkout, Signed Webhooks, Idempotency, Ledger & Subscriptions
        // =========================================================================
        String idempKey = "E2E-CHECKOUT-" + bookingId;
        MvcResult checkout1 = mockMvc.perform(post("/api/v1/payments/bookings/" + bookingId + "/checkout")
                        .header("Authorization", "Bearer " + tenantToken)
                        .header("Idempotency-Key", idempKey))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("INTENT"))
                .andExpect(jsonPath("$.paymentType").value("ACCOMMODATION"))
                .andReturn();
        JsonNode txNode = objectMapper.readTree(checkout1.getResponse().getContentAsString());
        String txId = txNode.get("id").asText();
        String providerRef = txNode.get("providerReference").asText();

        // Idempotent retry returns the exact same transaction
        mockMvc.perform(post("/api/v1/payments/bookings/" + bookingId + "/checkout")
                        .header("Authorization", "Bearer " + tenantToken)
                        .header("Idempotency-Key", idempKey))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(txId));

        String webhookPayload = """
                {"eventId":"evt-za-%s","eventType":"charge.success","providerReference":"%s"}
                """.formatted(bookingId.substring(0, 8), providerRef).trim();

        // Invalid signature MUST be rejected with 401
        mockMvc.perform(post("/api/v1/payments/webhooks/psp")
                        .header("X-RoamHome-Signature", "tampered-signature")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(webhookPayload))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_WEBHOOK_SIGNATURE"));

        // Valid HMAC-SHA512 webhook captures payment, confirms booking, issues agreement & posts balanced ledger
        String validSig = paymentLedgerService.computeHmacSha512(webhookPayload);
        mockMvc.perform(post("/api/v1/payments/webhooks/psp")
                        .header("X-RoamHome-Signature", validSig)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(webhookPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PROCESSED"))
                .andExpect(jsonPath("$.transactionStatus").value("CAPTURED"));

        // Duplicate webhook retry is safely ignored
        mockMvc.perform(post("/api/v1/payments/webhooks/psp")
                        .header("X-RoamHome-Signature", validSig)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(webhookPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DUPLICATE_IGNORED"));

        // Verify double-entry ledger for transaction has 3 balanced rows
        MvcResult ledgerRes = mockMvc.perform(get("/api/v1/payments/" + txId + "/ledger")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode ledgerRows = objectMapper.readTree(ledgerRes.getResponse().getContentAsString());
        assertThat(ledgerRows.size()).isEqualTo(3);

        // Digital Agreement issued automatically upon confirmation -> both parties accept
        MvcResult agreementsRes = mockMvc.perform(get("/api/v1/agreements/booking/" + bookingId)
                        .header("Authorization", "Bearer " + tenantToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].agreementType").value("INITIAL"))
                .andReturn();
        String agreementId = objectMapper.readTree(agreementsRes.getResponse().getContentAsString())
                .get(0).get("id").asText();

        mockMvc.perform(post("/api/v1/agreements/" + agreementId + "/accept")
                        .header("Authorization", "Bearer " + tenantToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tenantAcceptedAt").exists());
        mockMvc.perform(post("/api/v1/agreements/" + agreementId + "/accept")
                        .header("Authorization", "Bearer " + landlordToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.landlordAcceptedAt").exists());

        // Separate Membership Subscription (never bundled with rent)
        MvcResult subRes = mockMvc.perform(post("/api/v1/subscriptions/subscribe")
                        .header("Authorization", "Bearer " + tenantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"planCode\":\"TENANT_PLUS\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.monthlyPriceCents").value(21000))
                .andReturn();
        String subId = objectMapper.readTree(subRes.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(post("/api/v1/subscriptions/" + subId + "/cancel")
                        .header("Authorization", "Bearer " + tenantToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        // =========================================================================
        // MILESTONE 5: Extensions, Waitlist, Condition Reports, Maintenance, Reviews & Trust Passport
        // =========================================================================
        MvcResult extRes = mockMvc.perform(post("/api/v1/bookings/" + bookingId + "/extensions")
                        .header("Authorization", "Bearer " + tenantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"newCheckOutDate\":\"2027-07-29\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.extraDays").value(7))
                .andReturn();
        String extensionId = objectMapper.readTree(extRes.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(post("/api/v1/extensions/" + extensionId + "/decide")
                        .header("Authorization", "Bearer " + landlordToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"APPROVE\",\"note\":\"Extended by 7 days.\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        // Extension addendum agreement issued (now 2 versions)
        mockMvc.perform(get("/api/v1/agreements/booking/" + bookingId)
                        .header("Authorization", "Bearer " + tenantToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].agreementType").value("EXTENSION_ADDENDUM"));

        // Priority Waitlist join & leave
        MvcResult wlRes = mockMvc.perform(post("/api/v1/waitlist")
                        .header("Authorization", "Bearer " + otherTenantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "propertyId": "%s",
                                  "desiredCheckIn": "2027-07-05",
                                  "desiredDurationDays": 21,
                                  "occupancy": 1,
                                  "contactPreference": "EMAIL"
                                }
                                """.formatted(propertyId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andReturn();
        String waitlistId = objectMapper.readTree(wlRes.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(post("/api/v1/waitlist/" + waitlistId + "/leave")
                        .header("Authorization", "Bearer " + otherTenantToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("LEFT"));

        // Condition report & acknowledgement
        MvcResult crRes = mockMvc.perform(post("/api/v1/condition-reports")
                        .header("Authorization", "Bearer " + tenantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "bookingId": "%s",
                                  "reportType": "CHECK_IN",
                                  "rooms": [{"room": "Living Room", "condition": "EXCELLENT"}]
                                }
                                """.formatted(bookingId)))
                .andExpect(status().isCreated())
                .andReturn();
        String reportId = objectMapper.readTree(crRes.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(post("/api/v1/condition-reports/" + reportId + "/acknowledge")
                        .header("Authorization", "Bearer " + landlordToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.landlordAcknowledgedAt").exists());

        // Maintenance request & landlord resolution
        MvcResult maintRes = mockMvc.perform(post("/api/v1/maintenance")
                        .header("Authorization", "Bearer " + tenantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "propertyId": "%s",
                                  "bookingId": "%s",
                                  "category": "INTERNET_FIBRE",
                                  "urgency": "HIGH",
                                  "description": "ONT router power adapter flickering."
                                }
                                """.formatted(propertyId, bookingId)))
                .andExpect(status().isCreated())
                .andReturn();
        String maintId = objectMapper.readTree(maintRes.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(post("/api/v1/maintenance/" + maintId + "/update")
                        .header("Authorization", "Bearer " + landlordToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "RESOLVED",
                                  "contractorName": "Cape Fibre Tech",
                                  "finalCostCents": 45000,
                                  "resolutionNote": "Replaced ONT power unit and tested 100Mbps throughput."
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"));

        // Review BEFORE COMPLETED booking MUST fail
        mockMvc.perform(post("/api/v1/reviews")
                        .header("Authorization", "Bearer " + tenantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "bookingId": "%s",
                                  "overallRating": 5,
                                  "comment": "Premature review attempt"
                                }
                                """.formatted(bookingId)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("BOOKING_NOT_COMPLETED"));

        // Check-in -> Check-out (COMPLETED)
        mockMvc.perform(post("/api/v1/bookings/" + bookingId + "/check-in")
                        .header("Authorization", "Bearer " + tenantToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CHECKED_IN"));

        mockMvc.perform(post("/api/v1/bookings/" + bookingId + "/check-out")
                        .header("Authorization", "Bearer " + landlordToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        // Two-way reviews now succeed + public landlord response + duplicate review prevented
        MvcResult revRes = mockMvc.perform(post("/api/v1/reviews")
                        .header("Authorization", "Bearer " + tenantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "bookingId": "%s",
                                  "overallRating": 5,
                                  "ratingsBreakdown": {"cleanliness": 5, "wifi": 5, "safety": 5},
                                  "comment": "Exceptional 28-day stay in Newlands with zero loadshedding downtime."
                                }
                                """.formatted(bookingId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.reviewDirection").value("TENANT_TO_PROPERTY"))
                .andReturn();
        String reviewId = objectMapper.readTree(revRes.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(post("/api/v1/reviews/" + reviewId + "/respond")
                        .header("Authorization", "Bearer " + landlordToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"response\":\"Thank you Kagiso — welcome back to Newlands anytime!\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.publicResponse").exists());

        mockMvc.perform(post("/api/v1/reviews")
                        .header("Authorization", "Bearer " + tenantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "bookingId": "%s",
                                  "overallRating": 5,
                                  "comment": "Duplicate review"
                                }
                                """.formatted(bookingId)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("REVIEW_ALREADY_SUBMITTED"));

        // Trust Passport reflects completed bookings (1 seeded 30d + 1 new 28d = 2 stays, 58 days)
        mockMvc.perform(get("/api/v1/trust-passport/me")
                        .header("Authorization", "Bearer " + tenantToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completedBookingsCount").value(greaterThanOrEqualTo(2)))
                .andExpect(jsonPath("$.totalVerifiedStayDays").value(greaterThanOrEqualTo(58)));

        // Trust Passport PDF Export produces a valid PDF 1.4 statement with member summary
        MvcResult pdfRes = mockMvc.perform(get("/api/v1/trust-passport/me/pdf")
                        .header("Authorization", "Bearer " + tenantToken))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/pdf"))
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("roamhome-trust-passport")))
                .andReturn();
        String pdfContent = new String(pdfRes.getResponse().getContentAsByteArray(), java.nio.charset.StandardCharsets.ISO_8859_1);
        assertThat(pdfContent).startsWith("%PDF-1.4");
        assertThat(pdfContent).contains("Kagiso Maseko");
        assertThat(pdfContent).contains("VERIFIED TRUST PASSPORT STATEMENT");
        assertThat(pdfContent).contains("%%EOF");

        // =========================================================================
        // MILESTONE 6: Multi-Channel Notifications, Safety Centre Triage, Admin Metrics & Hardening
        // =========================================================================
        // Tenant received notifications throughout the booking & extension lifecycle
        MvcResult notifRes = mockMvc.perform(get("/api/v1/notifications/mine")
                        .header("Authorization", "Bearer " + tenantToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(greaterThan(0)))
                .andExpect(jsonPath("$.notifications.length()").value(greaterThan(0)))
                .andReturn();
        String firstNotifId = objectMapper.readTree(notifRes.getResponse().getContentAsString())
                .path("notifications").get(0).get("id").asText();

        mockMvc.perform(post("/api/v1/notifications/" + firstNotifId + "/read")
                        .header("Authorization", "Bearer " + tenantToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deliveryStatus").value("READ"));

        mockMvc.perform(post("/api/v1/notifications/read-all")
                        .header("Authorization", "Bearer " + tenantToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(0));

        // Update multi-channel preferences (enable WhatsApp, disable SMS)
        mockMvc.perform(put("/api/v1/notifications/preferences")
                        .header("Authorization", "Bearer " + tenantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "emailEnabled": true,
                                  "smsEnabled": false,
                                  "whatsappEnabled": true,
                                  "pushEnabled": true
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.whatsappEnabled").value(true))
                .andExpect(jsonPath("$.smsEnabled").value(false));

        // Safety Centre: Tenant opens case -> Tenant blocked from staff queue -> Support Ops triages & resolves
        MvcResult safetyRes = mockMvc.perform(post("/api/v1/safety/cases")
                        .header("Authorization", "Bearer " + tenantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "category": "UNSAFE_ACCOMMODATION",
                                  "severity": "HIGH",
                                  "propertyId": "%s",
                                  "bookingId": "%s",
                                  "description": "Exterior walkway motion light stopped working after storm.",
                                  "preferredContactMethod": "WHATSAPP"
                                }
                                """.formatted(propertyId, bookingId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andReturn();
        String safetyCaseId = objectMapper.readTree(safetyRes.getResponse().getContentAsString()).get("id").asText();

        // Tenant forbidden from accessing staff safety queue
        mockMvc.perform(get("/api/v1/safety/cases")
                        .header("Authorization", "Bearer " + tenantToken))
                .andExpect(status().isForbidden());

        // Support Ops lists queue and resolves case
        mockMvc.perform(get("/api/v1/safety/cases")
                        .header("Authorization", "Bearer " + opsToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(greaterThanOrEqualTo(4)));

        mockMvc.perform(post("/api/v1/safety/cases/" + safetyCaseId + "/triage")
                        .header("Authorization", "Bearer " + opsToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "RESOLVED",
                                  "resolutionNotes": "Electrician replaced exterior LED floodlight; verified working."
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"))
                .andExpect(jsonPath("$.resolvedAt").exists());

        // Verify WhatsApp outbox record was dispatched per updated preference!
        mockMvc.perform(get("/api/v1/notifications/mine").param("channel", "WHATSAPP")
                        .header("Authorization", "Bearer " + tenantToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.notifications.length()").value(greaterThanOrEqualTo(1)));

        // Admin Dashboard Metrics, Double-Entry Ledger Reconciliation & Tamper-Evident Audit Chain Verification
        mockMvc.perform(get("/api/v1/admin/metrics")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bookings.minimumStayInvariantHeld").value(true))
                .andExpect(jsonPath("$.financials.ledgerBalanced").value(true))
                .andExpect(jsonPath("$.financials.totalLedgerDebitsCents").value(greaterThan(0)))
                .andExpect(jsonPath("$.compliance.customerWalletEnabled").value(false))
                .andExpect(jsonPath("$.compliance.depositsEnabled").value(false))
                .andExpect(jsonPath("$.auditChain.valid").value(true));

        mockMvc.perform(get("/api/v1/admin/ledger/reconciliation")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balanced").value(true))
                .andExpect(jsonPath("$.totalEntries").value(greaterThanOrEqualTo(5)));

        mockMvc.perform(get("/api/v1/admin/audit-events/verify")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.totalEvents").value(greaterThan(5)));

        // =========================================================================
        // SPEC v1.0 COMPLETION CHECKS: Refund Reversal Ledger, Configurable Settings,
        // Landlord Shared Trust Passport, Review Moderation, Safety Appeal & Listing Pause
        // =========================================================================
        // 1. Landlord can inspect Tenant's permitted Trust Passport (no raw IDs, includes on-time payments & reviews)
        mockMvc.perform(get("/api/v1/trust-passport/tenant/aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaa2")
                        .header("Authorization", "Bearer " + landlordToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.onTimePaymentsCount").value(greaterThanOrEqualTo(1)));

        // 2. Flag & Admin Moderate review
        mockMvc.perform(post("/api/v1/reviews/" + reviewId + "/flag")
                        .header("Authorization", "Bearer " + landlordToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Moderation test\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.moderationStatus").value("FLAGGED"));

        mockMvc.perform(post("/api/v1/admin/reviews/" + reviewId + "/moderate")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"PUBLISHED\",\"note\":\"Verified genuine completed stay review\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.moderationStatus").value("PUBLISHED"));

        // 3. Tenant appeals resolved Safety Case -> status becomes APPEALED
        mockMvc.perform(post("/api/v1/safety/cases/" + safetyCaseId + "/appeal")
                        .header("Authorization", "Bearer " + tenantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Requesting confirmation of fixture warranty.\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPEALED"));

        // 4. Admin updates configurable platform fee bps (audit-logged) & verifies balanced refund reversal ledger
        mockMvc.perform(put("/api/v1/admin/settings")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"platformFeeBps\":450,\"activePromoCode\":\"LAUNCHZA\",\"promoDiscountBps\":100}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.platformFeeBps").value(450))
                .andExpect(jsonPath("$.activePromoCode").value("LAUNCHZA"));

        // Refund captured transaction & confirm double-entry ledger remains strictly balanced
        mockMvc.perform(post("/api/v1/payments/" + txId + "/refund")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"E2E refund verification\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REFUNDED"));

        mockMvc.perform(get("/api/v1/admin/ledger/reconciliation")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balanced").value(true));

        // 5. Landlord pauses & reactivates property listing
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .patch("/api/v1/properties/" + propertyId + "/status")
                        .header("Authorization", "Bearer " + landlordToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"PAUSED\",\"reason\":\"Seasonal refresh\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.listingStatus").value("PAUSED"));

        // Restore default platform fee bps (500) so subsequent tests keep standard 5%
        mockMvc.perform(put("/api/v1/admin/settings")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"platformFeeBps\":500}"))
                .andExpect(status().isOk());
    }
}
