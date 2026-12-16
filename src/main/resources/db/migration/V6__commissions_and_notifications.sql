-- =====================================================================
-- V6: Commissions (Fees and Commissions) and Notifications
-- =====================================================================

-- commission_rate is a fraction (0.4000 = 40% of the service fee).
CREATE TABLE commissions (
    commission_id     BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    agent_id          BIGINT         NOT NULL REFERENCES agents (agent_id),
    payment_id        BIGINT         NOT NULL REFERENCES payments (payment_id),
    commission_amount NUMERIC(19, 2) NOT NULL,
    commission_rate   NUMERIC(7, 4)  NOT NULL,
    status            VARCHAR(20)    NOT NULL DEFAULT 'CREDITED',
    created_at        TIMESTAMP      NOT NULL DEFAULT (now() AT TIME ZONE 'UTC'),
    CONSTRAINT uq_commissions_payment UNIQUE (payment_id),
    CONSTRAINT ck_commissions_amount CHECK (commission_amount >= 0),
    CONSTRAINT ck_commissions_rate CHECK (commission_rate >= 0 AND commission_rate <= 1),
    CONSTRAINT ck_commissions_status CHECK (status IN ('CREDITED', 'REVERSED'))
);

CREATE INDEX idx_commissions_agent ON commissions (agent_id, created_at);

-- channel: SMS, EMAIL, PUSH.
-- event_type is free text on purpose (PAYMENT_COMPLETED, PAYMENT_FAILED, ...):
-- the Notifications module can add event types without a migration.
CREATE TABLE notifications (
    notification_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    customer_id     BIGINT      NOT NULL REFERENCES customers (customer_id),
    payment_id      BIGINT      NOT NULL REFERENCES payments (payment_id),
    channel         VARCHAR(20) NOT NULL,
    event_type      VARCHAR(30) NOT NULL,
    message         TEXT        NOT NULL,
    status          VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    retry_count     INT         NOT NULL DEFAULT 0,
    created_at      TIMESTAMP   NOT NULL DEFAULT (now() AT TIME ZONE 'UTC'),
    sent_at         TIMESTAMP,
    CONSTRAINT ck_notifications_channel CHECK (channel IN ('SMS', 'EMAIL', 'PUSH')),
    CONSTRAINT ck_notifications_status CHECK (status IN ('PENDING', 'SENT', 'UNDELIVERED')),
    CONSTRAINT ck_notifications_retry CHECK (retry_count >= 0)
);

CREATE INDEX idx_notifications_status ON notifications (status);
CREATE INDEX idx_notifications_payment ON notifications (payment_id);
CREATE INDEX idx_notifications_customer ON notifications (customer_id);
