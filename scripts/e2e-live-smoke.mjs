/**
 * Live End-to-End Smoke Test for RoamHome South Africa (M1–M6 + Real Data)
 *
 * Usage:
 *   1. Start backend: cd backend && mvn spring-boot:run -Dspring-boot.run.profiles=local
 *   2. Optionally start frontend: cd frontend && npm run dev
 *   3. Run: node scripts/e2e-live-smoke.mjs
 */

import crypto from "node:crypto";

const API_BASE = process.env.ROAMHOME_API_BASE || "http://localhost:8080/api/v1";
const WEBHOOK_SECRET =
  process.env.ROAMHOME_PSP_WEBHOOK_SECRET || "roamhome-psp-webhook-secret-za-2026";

function assert(cond, message) {
  if (!cond) {
    throw new Error(`ASSERTION FAILED: ${message}`);
  }
}

async function api(path, { method = "GET", token, body, headers = {} } = {}) {
  const reqHeaders = { ...headers };
  if (token) reqHeaders.Authorization = `Bearer ${token}`;
  if (body !== undefined && typeof body !== "string") {
    reqHeaders["Content-Type"] = "application/json";
    body = JSON.stringify(body);
  }
  const res = await fetch(`${API_BASE}${path}`, { method, headers: reqHeaders, body });
  const text = await res.text();
  let json = null;
  try {
    json = text ? JSON.parse(text) : null;
  } catch {
    json = text;
  }
  return { status: res.status, headers: res.headers, json };
}

async function login(email) {
  const res = await api("/auth/login", {
    method: "POST",
    body: { email, password: "RoamHome2026!" },
  });
  assert(res.status === 200, `Login failed for ${email}: HTTP ${res.status}`);
  return res.json.accessToken;
}

async function run() {
  console.log(`Running RoamHome live E2E smoke test against ${API_BASE} ...`);

  // 1. Public real-data catalog + security headers
  const props = await api("/properties");
  assert(props.status === 200, `GET /properties failed (${props.status})`);
  assert(props.json.length >= 11, `Expected >= 11 active SA properties, got ${props.json.length}`);
  assert(
    props.headers.get("x-content-type-options") === "nosniff",
    "Missing X-Content-Type-Options: nosniff launch-hardening header"
  );
  console.log(`  [PASS] Real dataset loaded (${props.json.length} active SA listings + hardened headers)`);

  // 2. Role logins across Tenant, Landlord, Support Ops, Admin
  const tenantToken = await login("thabo.tenant@roamhome.app");
  const landlordToken = await login("ayanda.landlord@roamhome.app");
  const opsToken = await login("ops@roamhome.app");
  const adminToken = await login("admin@roamhome.app");
  console.log("  [PASS] Authenticated Tenant, Landlord, Support Ops & Admin");

  // 3. 14-day minimum stay enforcement on Sandton listing
  const sandtonId = "eeeeeeee-eeee-eeee-eeee-eeeeeeeeeee7";
  const badQuote = await api("/pricing/quote", {
    method: "POST",
    body: { propertyId: sandtonId, checkInDate: "2027-09-01", checkOutDate: "2027-09-14" },
  });
  assert(badQuote.status === 422 && badQuote.json.code === "MINIMUM_STAY_VIOLATION",
    "13-day quote must return 422 MINIMUM_STAY_VIOLATION");

  // 4. Create 14-day booking -> Landlord ACCEPT -> Hosted Checkout -> Signed HMAC Webhook
  const created = await api("/bookings", {
    method: "POST",
    token: tenantToken,
    body: {
      propertyId: sandtonId,
      checkInDate: "2027-09-01",
      checkOutDate: "2027-09-15",
      guestsCount: 1,
      tenantNote: "Live E2E smoke test stay in Sandton",
    },
  });
  assert(created.status === 201, `Booking creation failed (${created.status})`);
  const bookingId = created.json.id;

  const accepted = await api(`/bookings/${bookingId}/decision`, {
    method: "POST",
    token: landlordToken,
    body: { decision: "ACCEPT", note: "Approved via live E2E smoke test" },
  });
  assert(accepted.status === 200 && accepted.json.status === "PAYMENT_PENDING_HOLD",
    "Landlord accept failed");

  const checkout = await api(`/payments/bookings/${bookingId}/checkout`, {
    method: "POST",
    token: tenantToken,
    headers: { "Idempotency-Key": `LIVE-SMOKE-${bookingId}` },
  });
  assert(checkout.status === 201, "Hosted checkout creation failed");

  const payload = JSON.stringify({
    eventId: `live-evt-${Date.now()}`,
    eventType: "charge.success",
    providerReference: checkout.json.providerReference,
  });
  const sig = crypto.createHmac("sha512", WEBHOOK_SECRET).update(payload).digest("hex");
  const webhook = await api("/payments/webhooks/psp", {
    method: "POST",
    headers: { "Content-Type": "application/json", "X-RoamHome-Signature": sig },
    body: payload,
  });
  assert(webhook.status === 200 && webhook.json.transactionStatus === "CAPTURED",
    "Signed PSP webhook capture failed");
  console.log("  [PASS] 14-day booking -> Landlord Accept -> Signed PSP Webhook -> Confirmed");

  // 5. Safety Centre report + Support Ops triage + Notification dispatch
  const safetyCase = await api("/safety/cases", {
    method: "POST",
    token: tenantToken,
    body: {
      category: "PROPERTY_DISPUTE",
      severity: "MEDIUM",
      propertyId: sandtonId,
      bookingId,
      description: "Live E2E smoke verification safety case.",
      preferredContactMethod: "EMAIL",
    },
  });
  assert(safetyCase.status === 201, "Safety case creation failed");

  const triaged = await api(`/safety/cases/${safetyCase.json.id}/triage`, {
    method: "POST",
    token: opsToken,
    body: { status: "RESOLVED", resolutionNotes: "Verified and resolved in E2E smoke test." },
  });
  assert(triaged.status === 200 && triaged.json.status === "RESOLVED",
    "Support Ops safety case triage failed");

  const inbox = await api("/notifications/mine", { token: tenantToken });
  assert(inbox.status === 200 && inbox.json.notifications.length > 0,
    "Notifications inbox check failed");
  console.log("  [PASS] Safety Centre triage + Multi-channel Notifications verified");

  // 6. Admin Metrics, Double-Entry Ledger Reconciliation & SHA-256 Audit Chain Integrity
  const metrics = await api("/admin/metrics", { token: adminToken });
  assert(metrics.status === 200, "Admin metrics failed");
  assert(metrics.json.bookings.minimumStayInvariantHeld === true, "14-day invariant broken");
  assert(metrics.json.financials.ledgerBalanced === true, "Double-entry ledger imbalanced");
  assert(metrics.json.compliance.customerWalletEnabled === false, "Wallet must stay disabled");
  assert(metrics.json.auditChain.valid === true, "Audit SHA-256 hash chain invalid");
  console.log(
    `  [PASS] Admin Metrics, Ledger Balanced (${metrics.json.financials.totalLedgerDebitsCents}c), ` +
      `Audit Chain Verified (${metrics.json.auditChain.totalEvents} events)`
  );

  console.log("\nALL LIVE E2E SMOKE CHECKS PASSED!");
}

run().catch((err) => {
  console.error(err);
  process.exit(1);
});
