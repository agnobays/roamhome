# RoamHome Platform

Membership-based flexible accommodation marketplace built for **South Africa** (multi-market extensible).

> **Core Product Rule:** Every accommodation booking must be **at least 14 consecutive calendar days**, enforced across the UI, Java domain engine, and PostgreSQL constraints.

## Architecture Overview

- **`/backend`** — Java 21 LTS + Spring Boot 3.4 Modular Monolith (Maven, Spring Security 6 with 6-role RBAC, Flyway, PostgreSQL 16, OpenAPI 3 / Swagger UI).
- **`/frontend`** — React 18 + TypeScript + Vite + Tailwind CSS matching the visual design language of [roamhome.app](https://roamhome.app/) (without non-compliant customer wallets or placeholder US data).
- **`/data`** — Authentic South African JSON datasets (9 accounts across all 6 roles, 6 ZAR membership tiers, 12 verified/pending listings across Cape Town, Johannesburg, Pretoria, Durban & Stellenbosch, physical/digital inspection records, 14+ day bookings, two-way reviews, Safety Centre cases, and notifications).
- **`/scripts/e2e-live-smoke.mjs`** — Runnable live HTTP end-to-end smoke script exercising M1–M6 against a running backend.
- **`docker-compose.yml`** — Local PostgreSQL 16 (`btree_gist`), Redis 7, MinIO (S3-compatible private/public buckets), and Mailpit (SMTP preview).

### Regulatory Note (South Africa)
Per Section 9 of the RoamHome v1.0 Product & Technical Requirements, **no customer-funds wallet or direct deposit holding** is enabled. All accommodation and membership charges are architected for regulated South African Payment Service Providers (e.g., Paystack SA, Peach Payments, Stitch) via hosted/tokenised checkout and signed idempotent webhooks.

---

## Quick Start

### Option A: Zero-Docker Local Preview (Fastest)
1. **Start the Java Backend** (uses H2 in PostgreSQL-compatibility mode + pre-seeded South African demo data):
   ```bash
   cd backend
   mvn spring-boot:run -Dspring-boot.run.profiles=local
   ```
   - API: `http://localhost:8080/api/v1`
   - Swagger / OpenAPI UI: `http://localhost:8080/swagger-ui.html`

2. **Start the React Frontend**:
   ```bash
   cd frontend
   npm install
   npm run dev
   ```
   - App: `http://localhost:5173`

### Option B: Full Production-Parity Stack (Docker + PostgreSQL 16)
1. Start Docker Desktop, then run:
   ```bash
   docker compose up -d
   ```
2. Run the backend against PostgreSQL 16 (applies Flyway migrations including `btree_gist` overlap prevention and the 14-day `CHECK` constraint):
   ```bash
   cd backend
   mvn spring-boot:run
   ```

---

## Demo Accounts (Loaded from `data/users.json` in `local` profile)

| Role | Email | Password |
| :--- | :--- | :--- |
| Tenant / Member | `thabo.tenant@roamhome.app` | `RoamHome2026!` |
| Landlord | `naledi.landlord@roamhome.app` | `RoamHome2026!` |
| Verification Reviewer | `reviewer@roamhome.app` | `RoamHome2026!` |
| Support Ops | `ops@roamhome.app` | `RoamHome2026!` |
| Administrator | `admin@roamhome.app` | `RoamHome2026!` |

---

## Running End-to-End Tests

- **Backend Integration & Full Lifecycle E2E Suite (M1–M6 + Real Data):**
  ```bash
  cd backend
  mvn test
  ```
- **Live HTTP End-to-End Smoke Test (against a running backend):**
  ```bash
  node scripts/e2e-live-smoke.mjs
  ```

---

## Connecting to GitHub

1. Create a new empty repository on GitHub (e.g. `https://github.com/WebDev-SA/roamhome`).
2. Link and push from this workspace:
   ```bash
   git remote add origin https://github.com/WebDev-SA/roamhome.git
   git push -u origin main
   ```
