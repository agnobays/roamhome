# RoamHome South Africa — Real Dataset (`data/`)

This folder contains authentic South African seed datasets loaded automatically by [`LocalSeedDataRunner`](../backend/src/main/java/app/roamhome/common/LocalSeedDataRunner.java) under the `local` profile (and configurable via `roamhome.data.seed-dir` or `ROAMHOME_DATA_DIR`).

## Included Files

| File | Description |
| :--- | :--- |
| `users.json` | 9 South African accounts covering all 6 RBAC roles (`TENANT`, `LANDLORD`, `VERIFICATION_REVIEWER`, `SUPPORT_OPS`, `ADMIN`). |
| `membership-plans.json` | 6 ZAR membership tiers (3 Tenant: Basic R120, Plus R210, Premium R350; 3 Landlord: Starter R0, Professional R490, Portfolio R1,250). |
| `properties.json` | 12 South African 14+ day listings across **Cape Town** (Sea Point, Gardens, Claremont, Century City), **Johannesburg** (Rosebank, Sandton, Melville), **Pretoria** (Hatfield, Menlyn), **Durban** (Umhlanga Ridge, Morningside), and **Stellenbosch** (Central), spanning all 3 pricing modes (`HYBRID_14_DAY_BASE`, `PER_NIGHT`, `MONTHLY_TARGET_PRORATED`), Level 1 Digital vs Level 2 Physical Safety Checked badges, and 1 `PENDING_APPROVAL` listing. |
| `inspections.json` | Level 1 Digital & Level 2 Physical inspection checklists (electrical COC, smoke/fire safety, inverter/solar backup, fibre speed, habitability). |
| `bookings.json` | Historical `COMPLETED`, upcoming `CONFIRMED`, and `AWAITING_LANDLORD` 14+ day bookings (strictly `>= 14` consecutive days). |
| `reviews.json` | Verified two-way reviews tied strictly to `COMPLETED` stays. |
| `safety-cases.json` | Safety Centre cases in `OPEN`, `IN_REVIEW`, and `RESOLVED` states for Support Ops & Admin triage. |
| `notifications.json` | Initial in-app notifications for member and landlord accounts. |

## Demo Account Credentials

All seeded accounts share the local development password: **`RoamHome2026!`**

| Role | Email | Name |
| :--- | :--- | :--- |
| Tenant | `thabo.tenant@roamhome.app` | Thabo Mokoena |
| Tenant | `kagiso.tenant@roamhome.app` | Kagiso Maseko |
| Tenant | `amira.tenant@roamhome.app` | Amira Patel |
| Landlord | `naledi.landlord@roamhome.app` | Naledi van der Merwe |
| Landlord | `pieter.landlord@roamhome.app` | Pieter Botha |
| Landlord | `ayanda.landlord@roamhome.app` | Ayanda Zulu |
| Verification Reviewer | `reviewer@roamhome.app` | Sipho Dlamini |
| Support Ops | `ops@roamhome.app` | Zanele Nkosi |
| Administrator | `admin@roamhome.app` | RoamHome Admin |
