-- =====================================================================
-- V4: Wallet part of the Accounts and Wallet module
-- The ledger is the source of truth. available_balance / held_balance are a
-- cache, changed only in the same transaction as the ledger insert, under a
-- row lock on the wallet (see the wallet ADR).
-- =====================================================================

CREATE TABLE wallets (
    wallet_id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    customer_id       BIGINT REFERENCES customers (customer_id),
    agent_id          BIGINT REFERENCES agents (agent_id),
    available_balance NUMERIC(19, 2) NOT NULL DEFAULT 0,
    held_balance      NUMERIC(19, 2) NOT NULL DEFAULT 0,
    status            VARCHAR(20)    NOT NULL DEFAULT 'ACTIVE',
    version           BIGINT         NOT NULL DEFAULT 0,
    created_at        TIMESTAMP      NOT NULL DEFAULT (now() AT TIME ZONE 'UTC'),
    CONSTRAINT uq_wallets_customer UNIQUE (customer_id),
    CONSTRAINT uq_wallets_agent UNIQUE (agent_id),
    CONSTRAINT ck_wallets_one_owner CHECK (num_nonnulls(customer_id, agent_id) = 1),
    CONSTRAINT ck_wallets_available_non_negative CHECK (available_balance >= 0),
    CONSTRAINT ck_wallets_held_non_negative CHECK (held_balance >= 0),
    CONSTRAINT ck_wallets_status CHECK (status IN ('ACTIVE', 'FROZEN'))
);

-- amount is signed: positive increases the balance_type, negative decreases it.
--   TOPUP      AVAILABLE +x
--   HOLD       AVAILABLE -x  and  HELD +x      (two rows)
--   RELEASE    HELD -x       and  AVAILABLE +x (two rows)
--   CHARGE     HELD -x
--   REFUND     AVAILABLE +x
--   COMMISSION AVAILABLE +x   (agent wallet)
CREATE TABLE ledger_entries (
    ledger_entry_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    wallet_id       BIGINT         NOT NULL REFERENCES wallets (wallet_id),
    entry_type      VARCHAR(30)    NOT NULL,
    balance_type    VARCHAR(20)    NOT NULL,
    amount          NUMERIC(19, 2) NOT NULL,
    reference_type  VARCHAR(30)    NOT NULL,
    reference_id    BIGINT         NOT NULL,
    description     VARCHAR(255),
    created_at      TIMESTAMP      NOT NULL DEFAULT (now() AT TIME ZONE 'UTC'),
    CONSTRAINT ck_ledger_entry_type CHECK (entry_type IN ('TOPUP', 'HOLD', 'RELEASE', 'CHARGE', 'REFUND', 'COMMISSION')),
    CONSTRAINT ck_ledger_balance_type CHECK (balance_type IN ('AVAILABLE', 'HELD')),
    CONSTRAINT ck_ledger_reference_type CHECK (reference_type IN ('PAYMENT', 'TOPUP', 'REFUND', 'COMMISSION')),
    CONSTRAINT ck_ledger_amount_non_zero CHECK (amount <> 0),
    -- The same movement can never be written twice (safe retries).
    CONSTRAINT uq_ledger_movement UNIQUE (wallet_id, reference_type, reference_id, entry_type, balance_type)
);

CREATE INDEX idx_ledger_wallet_created ON ledger_entries (wallet_id, created_at);
CREATE INDEX idx_ledger_reference ON ledger_entries (reference_type, reference_id);

-- Append-only: ledger rows can be inserted but never changed or deleted.
CREATE FUNCTION prevent_ledger_modification() RETURNS trigger AS $$
BEGIN
    RAISE EXCEPTION 'ledger_entries is append-only';
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_ledger_append_only
    BEFORE UPDATE OR DELETE ON ledger_entries
    FOR EACH ROW EXECUTE FUNCTION prevent_ledger_modification();

CREATE TABLE top_ups (
    topup_id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    wallet_id             BIGINT         NOT NULL REFERENCES wallets (wallet_id),
    agent_id              BIGINT REFERENCES agents (agent_id),
    amount                NUMERIC(19, 2) NOT NULL,
    payment_method        VARCHAR(30)    NOT NULL,
    transaction_reference VARCHAR(100)   NOT NULL,
    status                VARCHAR(20)    NOT NULL DEFAULT 'PENDING',
    created_at            TIMESTAMP      NOT NULL DEFAULT (now() AT TIME ZONE 'UTC'),
    CONSTRAINT uq_top_ups_reference UNIQUE (transaction_reference),
    CONSTRAINT ck_top_ups_amount CHECK (amount > 0),
    CONSTRAINT ck_top_ups_method CHECK (payment_method IN ('CARD', 'AGENT_CASH')),
    CONSTRAINT ck_top_ups_status CHECK (status IN ('PENDING', 'COMPLETED', 'FAILED')),
    CONSTRAINT ck_top_ups_agent_cash CHECK (payment_method <> 'AGENT_CASH' OR agent_id IS NOT NULL)
);

CREATE INDEX idx_top_ups_wallet ON top_ups (wallet_id);
