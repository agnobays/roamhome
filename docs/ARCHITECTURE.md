# RoamHome Platform Architecture

## Core Principles
1. **14-Day Minimum Stay Invariant:** Enforced in UI date selection, Java domain validation (`PricingEngineService`), and PostgreSQL constraints (`CHECK ((check_out_date - check_in_date) >= 14)`).
2. **Overlap-Proof Bookings:** PostgreSQL `btree_gist` exclusion constraint prevents double-booking confirmed/held stays on the same property.
3. **Server-Side 6-Role RBAC:** `VISITOR`, `TENANT`, `LANDLORD`, `SUPPORT_OPS`, `VERIFICATION_REVIEWER`, `ADMIN` enforced via Spring Security 6 (`@PreAuthorize`) with tamper-evident SHA-256 hash-chained `audit_events`.
4. **Configurable Hybrid Pricing Engine:** Supports `HYBRID_14_DAY_BASE`, `PER_NIGHT`, and calendar-accurate `MONTHLY_TARGET_PRORATED` with immutable booking price snapshots.
5. **Two-Level Property Verification:** Level 1 Digital (`PROPERTY_DETAILS_VERIFIED`) strictly separated from Level 2 Physical Inspection (`PROPERTY_SAFETY_CHECKED`).
6. **South African Regulatory Alignment:** No customer-funds wallet or direct deposit holding (`customerWalletEnabled = false`, `depositsEnabled = false`). Membership fees are always billed separately from accommodation rent.
7. **Responsive Mobile-First UI:** Built with React, TypeScript, and Tailwind CSS using the visual identity of `roamhome.app`.

## Milestones
- **M0:** Monorepo, Java 21 + Spring Boot 3.4 backend, React responsive frontend, Docker Compose (`PostgreSQL 16`, `Redis`, `MinIO`, `Mailpit`), CI workflow.
- **M1:** Identity, RBAC, MFA, KYC & Landlord Authority verification workflow.
- **M2:** Property catalog, Level 1/2 verification & search.
- **M3:** 14-day booking engine, hybrid pricing snapshots, digital agreements, messaging.
- **M4:** SA Payment Service Provider (Paystack / Peach / Stitch), signed webhooks, subscriptions, double-entry ledger.
- **M5:** Trust Passport PDF/revocation, stay extensions, priority waitlists, condition reports, maintenance, two-way reviews.
- **M6:** Safety Centre case management, Admin dashboard metrics, multi-channel notifications, launch hardening.
