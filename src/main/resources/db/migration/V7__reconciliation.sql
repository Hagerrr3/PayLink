-- =====================================================================
-- V7: Reconciliation module (settlement files, matching, differences)
-- =====================================================================

CREATE TABLE settlement_files (
    settlement_file_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    biller_id          BIGINT       NOT NULL REFERENCES billers (biller_id),
    file_name          VARCHAR(255) NOT NULL,
    file_date          DATE         NOT NULL,
    status             VARCHAR(20)  NOT NULL DEFAULT 'RECEIVED',
    uploaded_at        TIMESTAMP    NOT NULL DEFAULT (now() AT TIME ZONE 'UTC'),
    CONSTRAINT uq_settlement_files_biller_date UNIQUE (biller_id, file_date),
    CONSTRAINT ck_settlement_files_status CHECK (status IN ('RECEIVED', 'PROCESSED', 'FAILED'))
);

CREATE TABLE settlement_records (
    settlement_record_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    settlement_file_id   BIGINT         NOT NULL REFERENCES settlement_files (settlement_file_id),
    payment_id           BIGINT REFERENCES payments (payment_id),
    biller_reference     VARCHAR(100)   NOT NULL,
    amount               NUMERIC(19, 2) NOT NULL,
    status               VARCHAR(20)    NOT NULL DEFAULT 'UNMATCHED',
    CONSTRAINT ck_settlement_records_status CHECK (status IN ('MATCHED', 'UNMATCHED', 'MISMATCH'))
);

CREATE INDEX idx_settlement_records_file_ref ON settlement_records (settlement_file_id, biller_reference);
CREATE INDEX idx_settlement_records_payment ON settlement_records (payment_id);

CREATE TABLE reconciliation_reports (
    report_id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    settlement_file_id BIGINT         NOT NULL REFERENCES settlement_files (settlement_file_id),
    total_records      INT            NOT NULL DEFAULT 0,
    matched_records    INT            NOT NULL DEFAULT 0,
    unmatched_records  INT            NOT NULL DEFAULT 0,
    discrepancy_amount NUMERIC(19, 2) NOT NULL DEFAULT 0,
    status             VARCHAR(20)    NOT NULL DEFAULT 'GENERATED',
    generated_at       TIMESTAMP      NOT NULL DEFAULT (now() AT TIME ZONE 'UTC'),
    CONSTRAINT uq_reconciliation_reports_file UNIQUE (settlement_file_id),
    CONSTRAINT ck_reconciliation_reports_counts CHECK (total_records >= 0 AND matched_records >= 0 AND unmatched_records >= 0),
    CONSTRAINT ck_reconciliation_reports_status CHECK (status IN ('GENERATED', 'UNDER_REVIEW', 'CLOSED'))
);

-- One row per difference found, including payments PayLink has that the file
-- does not list (hard case 7). Support reviews each one.
CREATE TABLE reconciliation_differences (
    difference_id        BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    report_id            BIGINT         NOT NULL REFERENCES reconciliation_reports (report_id),
    payment_id           BIGINT REFERENCES payments (payment_id),
    settlement_record_id BIGINT REFERENCES settlement_records (settlement_record_id),
    reviewed_by          BIGINT REFERENCES staff_users (staff_id),
    difference_type      VARCHAR(30)    NOT NULL,
    paylink_status       VARCHAR(20),
    biller_status        VARCHAR(20),
    amount               NUMERIC(19, 2) NOT NULL DEFAULT 0,
    review_status        VARCHAR(20)    NOT NULL DEFAULT 'OPEN',
    review_notes         VARCHAR(1000),
    created_at           TIMESTAMP      NOT NULL DEFAULT (now() AT TIME ZONE 'UTC'),
    CONSTRAINT ck_recon_diff_type CHECK (difference_type IN ('STATUS_MISMATCH', 'MISSING_IN_FILE',
                                                             'MISSING_IN_PAYLINK', 'AMOUNT_MISMATCH')),
    CONSTRAINT ck_recon_diff_review CHECK (review_status IN ('OPEN', 'REVIEWED')),
    CONSTRAINT ck_recon_diff_subject CHECK (payment_id IS NOT NULL OR settlement_record_id IS NOT NULL)
);

CREATE INDEX idx_recon_diff_report ON reconciliation_differences (report_id);
CREATE INDEX idx_recon_diff_review ON reconciliation_differences (review_status);
