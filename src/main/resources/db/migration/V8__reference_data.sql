-- =====================================================================
-- V8: Reference data from the brief (billers, fee rules, configuration)
-- No customers, agents, staff or wallets are seeded here. The first admin is
-- created by InitialAdminSeeder from environment variables, because a
-- password hash cannot be written in SQL by hand.
-- Business numbers (section 2.6) are rows, so an admin can change them.
-- =====================================================================

INSERT INTO billers (biller_name, category, integration_type) VALUES
    ('ElectroCo', 'ELECTRICITY', 'REST_JSON'),
    ('AquaCo',    'WATER',       'SOAP_XML'),
    ('TopUpNet',  'MOBILE',      'ASYNC_REST'),
    ('NetCo',     'INTERNET',    'BATCH_CSV');

-- Single payment limits (5 and 10,000 EGP) apply to every service.
INSERT INTO services (biller_id, service_name, description, min_amount, max_amount)
SELECT biller_id, v.service_name, v.description, 5.00, 10000.00
FROM billers b
JOIN (VALUES
    ('ElectroCo', 'Electricity Bill', 'Electricity bill payment'),
    ('AquaCo',    'Water Bill',       'Water bill payment'),
    ('TopUpNet',  'Mobile Top-Up',    'Mobile credit top-up'),
    ('NetCo',     'Internet Bill',    'Internet bill payment')
) AS v (biller_name, service_name, description) ON v.biller_name = b.biller_name;

-- Each biller asks for different input (FR-7).
INSERT INTO service_input_fields (service_id, field_name, field_label, data_type, is_required)
SELECT s.service_id, v.field_name, v.field_label, 'TEXT', TRUE
FROM services s
JOIN (VALUES
    ('Electricity Bill', 'meter_number',   'Meter number'),
    ('Water Bill',       'account_number', 'Water account number'),
    ('Mobile Top-Up',    'phone_number',   'Mobile phone number'),
    ('Internet Bill',    'line_number',    'Internet line number')
) AS v (service_name, field_name, field_label) ON v.service_name = s.service_name;

-- Fee rules (section 2.6).
INSERT INTO fee_rules (service_id, fee_type, fixed_amount, status)
SELECT service_id, 'FIXED', 2.50, 'ACTIVE'
FROM services WHERE service_name IN ('Electricity Bill', 'Water Bill');

INSERT INTO fee_rules (service_id, fee_type, percentage, minimum_fee, status)
SELECT service_id, 'PERCENTAGE', 0.0150, 1.00, 'ACTIVE'
FROM services WHERE service_name = 'Mobile Top-Up';

-- Internet: 2 EGP up to and including 200, 4 EGP above.
INSERT INTO fee_rules (service_id, fee_type, fixed_amount, threshold_amount, upper_fixed_amount, status)
SELECT service_id, 'TIERED', 2.00, 200.00, 4.00, 'ACTIVE'
FROM services WHERE service_name = 'Internet Bill';

-- Limits, rules and timings (editable without redeploying, FR-24).
INSERT INTO config_settings (config_key, config_value, description) VALUES
    ('daily_limit.BASIC',          '5000',  'Daily payment limit for basic accounts (EGP)'),
    ('daily_limit.VERIFIED',       '30000', 'Daily payment limit for verified accounts (EGP)'),
    ('payment.min',                '5',     'Minimum single payment (EGP)'),
    ('payment.max',                '10000', 'Maximum single payment (EGP)'),
    ('commission.rate',            '0.40',  'Agent commission as a fraction of the service fee'),
    ('velocity.max_payments',      '5',     'Payments allowed inside the velocity window'),
    ('velocity.window_seconds',    '60',    'Velocity window length in seconds'),
    ('velocity.block_minutes',     '10',    'Minutes an account is blocked after breaking the velocity rule'),
    ('biller.timeout_seconds',     '10',    'Timeout for live billers before a payment becomes UNKNOWN'),
    ('retry.delays_minutes',       '1,5,15','Re-query delays for payments in UNKNOWN'),
    ('notification.max_retries',   '3',     'Retries for a failed SMS or email before UNDELIVERED');
