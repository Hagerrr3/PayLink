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
CREATE TABLE notifications (
                               CREATE TABLE notifications (
    id UUID PRIMARY KEY,
    recipient VARCHAR(255) NOT NULL,
    message TEXT NOT NULL,
    channel VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL,
    attempts INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    sent_at TIMESTAMP WITH TIME ZONE,
    last_error TEXT,
    CONSTRAINT chk_notifications_channel
        CHECK (channel IN ('EMAIL', 'SMS', 'PUSH')),
    CONSTRAINT chk_notifications_status
        CHECK (status IN ('PENDING', 'SENT', 'UNDELIVERED')),
    CONSTRAINT chk_notifications_attempts
        CHECK (attempts >= 0)
);
