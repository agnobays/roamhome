import { test, expect, Page } from "@playwright/test";

async function signIn(page: Page, email: string, password = "RoamHome2026!") {
  await page.goto("/auth");
  await page.getByPlaceholder("you@example.co.za").fill(email);
  await page.getByPlaceholder("Minimum 8 characters").fill(password);
  await page.getByRole("button", { name: "Sign in", exact: true }).last().click();
  // Wait for navigation away from /auth
  await expect(page).not.toHaveURL(/\/auth/);
}

async function signOut(page: Page) {
  const signOutBtn = page.getByRole("button", { name: "Sign out" }).first();
  if (await signOutBtn.isVisible()) {
    await signOutBtn.click();
    await expect(page.getByRole("link", { name: "Sign in" }).first()).toBeVisible();
  }
}

test.describe("RoamHome South Africa — End-to-End Browser UI Suite", () => {
  test("1. Home & Explore load real South African dataset with city & Level 2 safety filters", async ({
    page,
  }) => {
    await page.goto("/");
    await expect(page.getByRole("heading", { level: 1 })).toContainText(
      "Home wherever life takes you"
    );
    await expect(page.getByText("14 consecutive days or longer")).toBeVisible();

    // Navigate to Explore Homes
    await page.getByRole("link", { name: "Explore Homes" }).first().click();
    await expect(page).toHaveURL(/\/explore/);
    await expect(page.getByRole("heading", { name: "Explore Verified 14+ Day Homes" })).toBeVisible();

    // Real data folder has >= 11 active South African properties
    await expect(page.getByText(/1[1-9]\s+home\(s\) found/)).toBeVisible();
    await expect(page.getByText("Sea Point Ocean-Breeze Loft")).toBeVisible();
    await expect(page.getByText("Hatfield Modern Student & Postgrad Suite")).toBeVisible();

    // Filter by Stellenbosch (from data/properties.json)
    await page.locator("select").selectOption("Stellenbosch");
    await expect(page.getByText("Stellenbosch Oak Avenue Academic Flat")).toBeVisible();
    await expect(page.getByText("Sea Point Ocean-Breeze Loft")).not.toBeVisible();

    // Clear city & enable Level 2 Physical Safety Checked filter
    await page.locator("select").selectOption("");
    await page.getByLabel("Level 2 Physical Safety Checked only").check();
    await expect(page.getByText("Sea Point Ocean-Breeze Loft")).toBeVisible();
    // Hatfield is Level 1 Digital only, so it must be excluded when Level 2 filter is active
    await expect(page.getByText("Hatfield Modern Student & Postgrad Suite")).not.toBeVisible();
  });

  test("2. 14-day minimum enforcement, Tenant booking request, Landlord approval & Payment confirmation", async ({
    page,
  }) => {
    const sandtonId = "eeeeeeee-eeee-eeee-eeee-eeeeeeeeeee7";
    await page.goto(`/home/${sandtonId}`);
    await expect(page.getByRole("heading", { name: "Sandton Central Skyview 1-Bed Suite" })).toBeVisible();

    // Live hybrid pricing breakdown renders for default 14-day stay
    await expect(page.getByText("Accommodation (14 days)")).toBeVisible();
    await expect(page.getByText("Total accommodation due")).toBeVisible();

    // Attempt invalid 10-day stay (2027-10-01 -> 2027-10-11) — server & UI enforce 14-day minimum
    const dateInputs = page.locator('input[type="date"]');
    await dateInputs.nth(0).fill("2027-10-01");
    await dateInputs.nth(1).fill("2027-10-11");
    await expect(page.locator("#booking-card").getByText(/14 consecutive/i)).toBeVisible();
    await expect(page.locator('#booking-card button[type="submit"]')).toBeDisabled();

    // Fix check-out to valid 14-day stay (2027-10-15)
    await dateInputs.nth(1).fill("2027-10-15");
    await expect(page.getByText("Accommodation (14 days)")).toBeVisible();
    await expect(page.locator('#booking-card button[type="submit"]')).toBeEnabled();

    // Unauthenticated click redirects to /auth?redirect=...
    await page.locator('#booking-card button[type="submit"]').click();
    await expect(page).toHaveURL(/\/auth\?redirect=/);

    // Quick-fill Demo Tenant and sign in
    await page.getByRole("button", { name: "Demo Tenant" }).click();
    await page.getByRole("button", { name: "Sign in", exact: true }).last().click();
    await expect(page).toHaveURL(new RegExp(`/home/${sandtonId}`));

    // Re-enter deterministic 14-day dates and submit booking request
    await dateInputs.nth(0).fill("2027-10-01");
    await dateInputs.nth(1).fill("2027-10-15");
    await page
      .getByPlaceholder("Share your stay purpose or arrival timing...")
      .fill("Playwright UI E2E 14-day Sandton stay");
    await page.getByRole("button", { name: "Request 14-Day Stay" }).click();
    await expect(page.getByText(/Booking request submitted.*AWAITING_LANDLORD/)).toBeVisible();

    // Sign out -> Sign in as Sandton's Landlord (Ayanda Zulu) & Accept booking
    await signOut(page);
    await signIn(page, "ayanda.landlord@roamhome.app");
    await expect(page).toHaveURL(/\/landlord/);
    await expect(page.getByText("Playwright UI E2E 14-day Sandton stay")).toBeVisible();

    const bookingCard = page
      .locator("div.rounded-2xl")
      .filter({ hasText: "Playwright UI E2E 14-day Sandton stay" })
      .first();
    await bookingCard.getByRole("button", { name: "Accept" }).click();
    await expect(page.getByText("Booking updated: ACCEPT.")).toBeVisible();

    // Sign out -> Sign in as Tenant -> Confirm Payment on Trust Passport page
    await signOut(page);
    await signIn(page, "thabo.tenant@roamhome.app");
    await expect(page).toHaveURL(/\/trust-passport/);
    await expect(page.getByRole("heading", { name: "RoamHome Trust Passport" })).toBeVisible();
    await expect(page.getByRole("heading", { name: "Thabo Mokoena" })).toBeVisible();

    const confirmBtn = page
      .getByRole("button", { name: "Complete Payment & Confirm Stay" })
      .first();
    await expect(confirmBtn).toBeVisible();
    await confirmBtn.click();
    await expect(page.getByText(/booking status updated to CONFIRMED/i)).toBeVisible();
  });

  test("3. Milestone 6: Notifications inbox, preferences toggle & mark all read", async ({
    page,
  }) => {
    await signIn(page, "thabo.tenant@roamhome.app");

    // Click Notifications bell in Navbar
    await page.getByRole("link", { name: "Notifications" }).click();
    await expect(page).toHaveURL(/\/notifications/);
    await expect(
      page.getByRole("heading", { name: "Notifications & Preferences" })
    ).toBeVisible();

    // Verify seeded + booking notifications are rendered
    await expect(page.getByText("Your RoamHome stay is confirmed").first()).toBeVisible();

    // Toggle WhatsApp Updates channel ON
    const whatsappBtn = page.getByRole("button", { name: /WhatsApp Updates/i });
    await whatsappBtn.click();
    await expect(page.getByText("Notification channel preferences saved.")).toBeVisible();
    await expect(whatsappBtn).toContainText("ON");

    // Mark all unread notifications read
    const markAllBtn = page.getByRole("button", { name: /Mark all .* read/i });
    if (await markAllBtn.isVisible()) {
      await markAllBtn.click();
      await expect(page.getByText("Inbox (0 unread)")).toBeVisible();
    }
  });

  test("4. Milestone 6: Safety Centre report -> Support Ops triage -> Admin hardening console", async ({
    page,
  }) => {
    // Tenant opens a Safety Centre case
    await signIn(page, "thabo.tenant@roamhome.app");
    await page.getByRole("link", { name: "Safety Centre" }).first().click();
    await expect(page).toHaveURL(/\/safety/);

    // Mandatory SA Emergency Services Disclaimer visible
    await expect(
      page.getByRole("heading", {
        name: "RoamHome Support is NOT an Emergency Response Service",
      })
    ).toBeVisible();
    await expect(page.getByText("10111")).toBeVisible();
    await expect(page.getByText("0800 428 428")).toBeVisible();

    const uniqueIssue = `Playwright UI safety check ${Date.now()}`;
    await page
      .getByPlaceholder("Describe what happened, including relevant dates or listing references...")
      .fill(uniqueIssue);
    await page.getByRole("button", { name: "Submit Safety Case" }).click();
    await expect(page.getByText(/Case logged with reference RH-SAFE-/)).toBeVisible();

    // Support Ops signs in -> lands on /admin -> triages & resolves the new case
    await signOut(page);
    await page.goto("/auth");
    await page.getByRole("button", { name: "Demo Support Ops" }).click();
    await page.getByRole("button", { name: "Sign in", exact: true }).last().click();
    await expect(page).toHaveURL(/\/admin/);
    await expect(
      page.getByRole("heading", { name: "Admin & Operations Command Centre" })
    ).toBeVisible();

    await page.getByRole("button", { name: /Safety Queue/i }).click();
    const caseCard = page.locator("div.rounded-2xl").filter({ hasText: uniqueIssue }).first();
    await expect(caseCard).toBeVisible();
    await caseCard
      .getByPlaceholder("Triage / resolution note (sent to reporter & audit-logged)...")
      .fill("Resolved during Playwright browser E2E verification.");
    await caseCard.getByRole("button", { name: "Mark Resolved" }).click();
    await expect(page.getByText(/updated to RESOLVED; reporter notified/)).toBeVisible();

    // Admin signs in -> verifies Hardening Controls, Audit Chain, Ledger & Users table
    await signOut(page);
    await page.goto("/auth");
    await page.getByRole("button", { name: "Demo Admin" }).click();
    await page.getByRole("button", { name: "Sign in", exact: true }).last().click();
    await expect(page).toHaveURL(/\/admin/);

    await expect(page.getByText("14-day invariant: HELD")).toBeVisible();
    await expect(page.getByText("DISABLED (Compliant)").first()).toBeVisible();
    await expect(page.getByText(/VERIFIED \(\d+ events\)/)).toBeVisible();
    await expect(page.getByText("BALANCED (Debits == Credits)")).toBeVisible();

    // Inspect Users tab
    await page.getByRole("button", { name: /Users \(/i }).click();
    await expect(page.getByText("ops@roamhome.app")).toBeVisible();
    await expect(page.getByText("thabo.tenant@roamhome.app")).toBeVisible();
  });

  test("5. Mobile responsive layout (390x844): drawer navigation & sticky mobile booking CTA", async ({
    page,
  }) => {
    await page.setViewportSize({ width: 390, height: 844 });
    await page.goto("/");

    // Open mobile navigation drawer
    await page.getByRole("button", { name: "Toggle navigation menu" }).click();
    await page.getByRole("link", { name: "Explore Homes" }).last().click();
    await expect(page).toHaveURL(/\/explore/);

    // Open Sea Point listing & verify sticky mobile CTA + zero horizontal overflow
    await page.getByText("Sea Point Ocean-Breeze Loft").first().click();
    await expect(page).toHaveURL(/\/home\/eeeeeeee-eeee-eeee-eeee-eeeeeeeeeee1/);
    await expect(page.getByRole("link", { name: "Book Stay" })).toBeVisible();

    const hasHorizontalOverflow = await page.evaluate(
      () => document.documentElement.scrollWidth > document.documentElement.clientWidth
    );
    expect(hasHorizontalOverflow).toBe(false);
  });

  test("6. Full M2-M5 UI: Favorites, Waitlist, Reviews, Trust Passport PDF, Subscriptions, Stay Workspace & Landlord Tools", async ({
    page,
  }) => {
    // 1. Tenant signs in, inspects Sea Point public reviews & inspection history, saves favorite, joins waitlist
    await signIn(page, "thabo.tenant@roamhome.app");
    await page.goto("/home/eeeeeeee-eeee-eeee-eeee-eeeeeeeeeee1");
    await expect(page.getByText("Verification & Inspection History")).toBeVisible();
    await expect(page.getByText("Verified Stay Reviews")).toBeVisible();
    await expect(page.getByText(/Seamless 28-day stay in Sea Point/)).toBeVisible();

    await page.getByRole("button", { name: "Save Home" }).click();
    await expect(page.getByRole("button", { name: "Saved" })).toBeVisible();

    await page.getByRole("button", { name: /Join Priority Waitlist/i }).click();
    await expect(page.getByText(/Added to priority waitlist/i)).toBeVisible();

    // 2. Trust Passport: Download PDF statement, subscribe to Plus plan, submit correction, open Stay Workspace
    await page.goto("/trust-passport");
    await page.getByRole("button", { name: "Download PDF Statement" }).click();
    await expect(page.getByText(/Trust Passport PDF statement downloaded/i)).toBeVisible();

    await page.getByRole("button", { name: "Subscribe to Plus" }).click();
    await expect(page.getByText(/Membership plan TENANT_PLUS activated/i)).toBeVisible();

    await page
      .getByPlaceholder("Explain what should be reviewed...")
      .fill("Confirming all 28 Cape Town stay days are reflected.");
    await page.getByRole("button", { name: "Submit Correction Request" }).click();
    await expect(page.getByText(/correction request submitted/i)).toBeVisible();

    // Open Stay Workspace on the CONFIRMED booking from Test 2
    const confirmedCard = page
      .locator("div.rounded-2xl")
      .filter({ hasText: "CONFIRMED" })
      .first();
    await confirmedCard.getByRole("link", { name: /Open Stay Workspace/i }).click();
    await expect(page).toHaveURL(/\/bookings\//);

    // 3. Inside Stay Workspace: Accept Digital Agreement -> Send Message -> Request Extension -> Ops -> Check-in/out -> Review
    await page.getByRole("button", { name: /Accept Digital Agreement/i }).click();
    await expect(page.getByText(/Agreement v1 accepted/i)).toBeVisible();

    await page.getByRole("button", { name: /Messages \(/i }).click();
    await page
      .getByPlaceholder("Write a message about check-in, keys, or stay logistics...")
      .fill("Arriving at 14:00 SAST, see you at reception.");
    await page.getByRole("button", { name: "Send" }).click();
    await expect(page.getByText("Arriving at 14:00 SAST, see you at reception.")).toBeVisible();

    await page.getByRole("button", { name: /Extensions \(/i }).click();
    await page.getByRole("button", { name: "Submit Extension Request" }).click();
    await expect(page.getByText(/Stay extension requested/i)).toBeVisible();

    await page.getByRole("button", { name: /Condition & Maintenance/i }).click();
    await page.getByRole("button", { name: "Log Condition Report" }).click();
    await expect(page.getByText(/CHECK_IN condition report recorded/i)).toBeVisible();

    await page
      .getByPlaceholder("Describe the maintenance issue and convenient access times...")
      .fill("Desk lamp bulb needs replacement.");
    await page.getByRole("button", { name: "Submit Maintenance Ticket" }).click();
    await expect(page.getByText("Maintenance ticket logged.")).toBeVisible();

    // Check-In -> Check-Out (COMPLETED) -> Publish 5-Star Verified Review
    await page.getByRole("button", { name: "Confirm Check-In" }).click();
    await expect(page.getByText(/Stay checked in/i)).toBeVisible();
    await page.getByRole("button", { name: /Confirm Check-Out/i }).click();
    await expect(page.getByText(/Stay completed! Two-way reviews are now unlocked/i)).toBeVisible();

    await page.getByRole("button", { name: /Two-Way Reviews/i }).click();
    await page
      .getByPlaceholder("Share an honest summary of your verified 14+ day stay...")
      .fill("Fantastic 14-day stay with backup generator and great security!");
    await page.getByRole("button", { name: "Publish Verified Review" }).click();
    await expect(page.getByText("Verified stay review published!")).toBeVisible();

    // 4. Landlord signs in -> Lists New Property & Creates Availability Block
    await signOut(page);
    await signIn(page, "ayanda.landlord@roamhome.app");
    await expect(page).toHaveURL(/\/landlord/);

    await page.getByRole("button", { name: "List New Property" }).click();
    await page.getByPlaceholder("e.g. Green Point Urban Loft").fill("Green Point Playwright Loft");
    await page
      .getByPlaceholder("15 Somerset Road, Green Point, Cape Town, 8005")
      .fill("22 Main Road, Green Point, Cape Town, 8005");
    await page
      .getByPlaceholder(/Highlight fibre Wi-Fi/)
      .fill("Bright furnished apartment with inverter backup and fibre.");
    await page.getByRole("button", { name: "Submit Listing for Verification" }).click();
    await expect(
      page.getByText(/Listing "Green Point Playwright Loft" submitted \(PENDING_APPROVAL\)/)
    ).toBeVisible();

    await page.getByRole("button", { name: "Block Dates" }).click();
    await expect(page.getByText(/Availability block added/i)).toBeVisible();

    // Verify Landlord Analytics strip & inline Tenant Trust Passport inspection
    await expect(page.getByText("Target Attainment")).toBeVisible();
    await page.getByRole("button", { name: "Inspect Tenant Trust Passport" }).first().click();
    await expect(page.getByText(/Permitted Tenant Trust Passport:/i)).toBeVisible();

    // Verify Admin Configurable Platform Settings & Moderation/Oversight tab
    await signOut(page);
    await signIn(page, "admin@roamhome.app");
    await expect(page).toHaveURL(/\/admin/);
    await page.getByRole("button", { name: "Save Settings" }).click();
    await expect(page.getByText(/platform fee & promotion settings saved/i)).toBeVisible();
    await page.getByRole("button", { name: /Moderation & Ops/i }).click();
    await expect(page.getByText(/Review Moderation \(/i)).toBeVisible();
    await expect(page.getByText(/Priority Waitlist Oversight \(/i)).toBeVisible();
  });
});
