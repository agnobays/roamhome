-- Configurable Indicative Membership Plans (PRD Section 9 - Page 8)
-- Note: Membership fees are strictly separate from accommodation booking totals.
-- No customer-funds wallet is advertised or enabled.

INSERT INTO membership_plans (id, code, audience, name, monthly_price_cents, currency, description, features_json, active, indicative_pricing)
VALUES
    ('11111111-1111-1111-1111-111111111101', 'TENANT_BASIC', 'TENANT', 'Basic', 12000, 'ZAR',
     'Access verified 14+ day flexible homes across South Africa with a portable Trust Passport.',
     '["Verified 14+ day listings across South Africa","Identity verification & RoamHome Trust Passport","Digital booking agreements & transparent breakdown","Standard member support"]',
     TRUE, TRUE),
    ('11111111-1111-1111-1111-111111111102', 'TENANT_PLUS', 'TENANT', 'Plus', 21000, 'ZAR',
     'Built for flexible young professionals and students moving between cities.',
     '["Everything in Basic","Priority waitlist matching alerts","Faster verification & stay extension support","Downloadable Trust Passport rental history statements","Enhanced support"]',
     TRUE, TRUE),
    ('11111111-1111-1111-1111-111111111103', 'TENANT_PREMIUM', 'TENANT', 'Premium', 35000, 'ZAR',
     'Maximum mobility with priority assistance across the RoamHome network.',
     '["Everything in Plus","Priority access to newly verified homes","Dedicated relocation & extension coordination","Priority Safety Centre & concierge support"]',
     TRUE, TRUE),
    ('22222222-2222-2222-2222-222222222201', 'LANDLORD_STARTER', 'LANDLORD', 'Starter', 0, 'ZAR',
     'List your verified property and attract quality 14+ day stays.',
     '["Up to 2 verified properties","14+ day booking engine & availability calendar","Tenant Trust Passport review","Digital agreements & payout statements"]',
     TRUE, TRUE),
    ('22222222-2222-2222-2222-222222222202', 'LANDLORD_PROFESSIONAL', 'LANDLORD', 'Professional', 49000, 'ZAR',
     'Tools for active landlords and multi-unit hosts.',
     '["Up to 10 verified properties","Rental target attainment analytics","Check-in/out condition reports & maintenance tracking","Priority verification & listing support"]',
     TRUE, TRUE),
    ('22222222-2222-2222-2222-222222222203', 'LANDLORD_PORTFOLIO', 'LANDLORD', 'Portfolio', 125000, 'ZAR',
     'Portfolio management for property managers and institutional hosts.',
     '["Unlimited properties & team permissions","Dedicated portfolio analytics & statements","Custom payout reporting & SLA support","Physical safety inspection scheduling"]',
     TRUE, TRUE);
