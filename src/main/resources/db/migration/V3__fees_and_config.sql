-- =====================================================================
-- V3: Fees and Commissions module + editable configuration (FR-16, FR-24)
-- Fee values and limits live in data, never in code, so an admin can edit
-- them without redeploying.
-- =====================================================================

-- fee_type semantics:
--   FIXED       fee = fixed_amount
--   PERCENTAGE  fee = max(amount * percentage, minimum_fee)
--   TIERED      fee = fixed_amount when amount <= threshold_amount,
--               otherwise upper_fixed_amount
CREATE TABLE fee_rules (
    fee_rule_id        BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    service_id         BIGINT      NOT NULL REFERENCES services (service_id),
    fee_type           VARCHAR(20) NOT NULL,
    fixed_amount       NUMERIC(19, 2),
    percentage         NUMERIC(7, 4),
    minimum_fee        NUMERIC(19, 2),
    threshold_amount   NUMERIC(19, 2),
    upper_fixed_amount NUMERIC(19, 2),
    status             VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    CONSTRAINT ck_fee_rules_type CHECK (fee_type IN ('FIXED', 'PERCENTAGE', 'TIERED')),
    CONSTRAINT ck_fee_rules_status CHECK (status IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT ck_fee_rules_percentage CHECK (percentage IS NULL OR (percentage >= 0 AND percentage <= 1)),
    CONSTRAINT ck_fee_rules_fixed CHECK (fee_type <> 'FIXED' OR fixed_amount IS NOT NULL),
    CONSTRAINT ck_fee_rules_percentage_type CHECK (fee_type <> 'PERCENTAGE' OR (percentage IS NOT NULL AND minimum_fee IS NOT NULL)),
    CONSTRAINT ck_fee_rules_tiered CHECK (fee_type <> 'TIERED' OR (fixed_amount IS NOT NULL AND threshold_amount IS NOT NULL AND upper_fixed_amount IS NOT NULL))
);

-- At most one ACTIVE fee rule per service.
CREATE UNIQUE INDEX uq_fee_rules_one_active_per_service ON fee_rules (service_id) WHERE status = 'ACTIVE';

-- discount_value is the fraction of the fee that is waived (1.0000 = fee becomes 0).
CREATE TABLE promotions (
    promotion_id   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    biller_id      BIGINT         NOT NULL REFERENCES billers (biller_id),
    promotion_name VARCHAR(100)   NOT NULL,
    discount_type  VARCHAR(20)    NOT NULL DEFAULT 'FULL_WAIVER',
    discount_value NUMERIC(19, 4) NOT NULL DEFAULT 1.0000,
    effective_from TIMESTAMP      NOT NULL,
    effective_to   TIMESTAMP      NOT NULL,
    status         VARCHAR(20)    NOT NULL DEFAULT 'ACTIVE',
    CONSTRAINT ck_promotions_dates CHECK (effective_from < effective_to),
    CONSTRAINT ck_promotions_type CHECK (discount_type IN ('FULL_WAIVER', 'PERCENT_OFF')),
    CONSTRAINT ck_promotions_value CHECK (discount_value >= 0 AND discount_value <= 1),
    CONSTRAINT ck_promotions_status CHECK (status IN ('ACTIVE', 'INACTIVE'))
);

CREATE INDEX idx_promotions_biller_dates ON promotions (biller_id, effective_from, effective_to);

-- Limits, velocity rule, timeouts, retry schedule and commission rate (seeded in V8).
CREATE TABLE config_settings (
    config_key   VARCHAR(100) PRIMARY KEY,
    config_value VARCHAR(255) NOT NULL,
    description  VARCHAR(255),
    updated_at   TIMESTAMP    NOT NULL DEFAULT (now() AT TIME ZONE 'UTC'),
    updated_by   BIGINT REFERENCES staff_users (staff_id)
);
