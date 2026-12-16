-- =====================================================================
-- V1: Accounts module (customers, agents, staff users) + shared audit log
-- Owner: Accounts and Wallet
-- Conventions for ALL migrations:
--   * Keys are BIGINT identity columns (the Java entities use Long).
--   * Money is NUMERIC(19,2). Percentages/rates are fractions (1.5% = 0.0150).
--   * Timestamps are TIMESTAMP (no zone) holding UTC, matching LocalDateTime.
--   * Enum-like columns are VARCHAR with a CHECK; the strings must match the Java enums.
-- =====================================================================

CREATE TABLE customers (
    customer_id        BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    full_name          VARCHAR(150) NOT NULL,
    phone_number       VARCHAR(20)  NOT NULL,
    email              VARCHAR(255) NOT NULL,
    password_hash      VARCHAR(255) NOT NULL,
    verification_level VARCHAR(20)  NOT NULL DEFAULT 'BASIC',
    status             VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
    blocked_until      TIMESTAMP,
    created_at         TIMESTAMP    NOT NULL DEFAULT (now() AT TIME ZONE 'UTC'),
    CONSTRAINT uq_customers_phone UNIQUE (phone_number),
    CONSTRAINT uq_customers_email UNIQUE (email),
    CONSTRAINT ck_customers_level CHECK (verification_level IN ('BASIC', 'VERIFIED')),
    CONSTRAINT ck_customers_status CHECK (status IN ('ACTIVE', 'BLOCKED'))
);

CREATE TABLE agents (
    agent_id      BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    full_name     VARCHAR(150) NOT NULL,
    phone_number  VARCHAR(20)  NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    shop_name     VARCHAR(150) NOT NULL,
    shop_address  VARCHAR(255) NOT NULL,
    status        VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
    created_at    TIMESTAMP    NOT NULL DEFAULT (now() AT TIME ZONE 'UTC'),
    CONSTRAINT uq_agents_phone UNIQUE (phone_number),
    CONSTRAINT ck_agents_status CHECK (status IN ('ACTIVE', 'BLOCKED'))
);

CREATE TABLE staff_users (
    staff_id      BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    full_name     VARCHAR(150) NOT NULL,
    email         VARCHAR(255) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role          VARCHAR(20)  NOT NULL,
    status        VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
    created_at    TIMESTAMP    NOT NULL DEFAULT (now() AT TIME ZONE 'UTC'),
    CONSTRAINT uq_staff_users_email UNIQUE (email),
    CONSTRAINT ck_staff_users_role CHECK (role IN ('ADMIN', 'SUPPORT')),
    CONSTRAINT ck_staff_users_status CHECK (status IN ('ACTIVE', 'BLOCKED'))
);

-- Shared by every module. actor_id has no foreign key on purpose: it points to
-- customers, agents or staff_users depending on actor_type (NULL for SYSTEM).
CREATE TABLE audit_logs (
    audit_id    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    actor_type  VARCHAR(20)   NOT NULL,
    actor_id    BIGINT,
    action      VARCHAR(50)   NOT NULL,
    entity_type VARCHAR(50)   NOT NULL,
    entity_id   BIGINT,
    reason      VARCHAR(1000),
    details     TEXT,
    created_at  TIMESTAMP     NOT NULL DEFAULT (now() AT TIME ZONE 'UTC'),
    CONSTRAINT ck_audit_logs_actor_type CHECK (actor_type IN ('CUSTOMER', 'AGENT', 'STAFF', 'SYSTEM')),
    CONSTRAINT ck_audit_logs_actor_id CHECK (actor_type = 'SYSTEM' OR actor_id IS NOT NULL)
);

CREATE INDEX idx_audit_logs_entity ON audit_logs (entity_type, entity_id);
CREATE INDEX idx_audit_logs_actor ON audit_logs (actor_type, actor_id);
CREATE INDEX idx_audit_logs_created_at ON audit_logs (created_at);
