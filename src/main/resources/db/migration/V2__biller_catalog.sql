-- =====================================================================
-- V2: Biller Catalog module (billers, services, required input fields)
-- Adding a new biller (hard case 8) = new rows here, no new tables.
-- =====================================================================

CREATE TABLE billers (
    biller_id        BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    biller_name      VARCHAR(100) NOT NULL,
    category         VARCHAR(30)  NOT NULL,
    integration_type VARCHAR(30)  NOT NULL,
    status           VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
    CONSTRAINT uq_billers_name UNIQUE (biller_name),
    CONSTRAINT ck_billers_category CHECK (category IN ('ELECTRICITY', 'WATER', 'MOBILE', 'INTERNET')),
    CONSTRAINT ck_billers_integration CHECK (integration_type IN ('REST_JSON', 'SOAP_XML', 'ASYNC_REST', 'BATCH_CSV')),
    CONSTRAINT ck_billers_status CHECK (status IN ('ACTIVE', 'DISABLED'))
);

CREATE TABLE services (
    service_id   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    biller_id    BIGINT         NOT NULL REFERENCES billers (biller_id),
    service_name VARCHAR(100)   NOT NULL,
    description  VARCHAR(255),
    min_amount   NUMERIC(19, 2) NOT NULL,
    max_amount   NUMERIC(19, 2) NOT NULL,
    status       VARCHAR(20)    NOT NULL DEFAULT 'ACTIVE',
    CONSTRAINT uq_services_biller_name UNIQUE (biller_id, service_name),
    CONSTRAINT ck_services_amounts CHECK (min_amount >= 0 AND max_amount >= min_amount),
    CONSTRAINT ck_services_status CHECK (status IN ('ACTIVE', 'DISABLED'))
);

CREATE INDEX idx_services_biller ON services (biller_id);

CREATE TABLE service_input_fields (
    field_id    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    service_id  BIGINT       NOT NULL REFERENCES services (service_id),
    field_name  VARCHAR(50)  NOT NULL,
    field_label VARCHAR(100) NOT NULL,
    data_type   VARCHAR(20)  NOT NULL DEFAULT 'TEXT',
    is_required BOOLEAN      NOT NULL DEFAULT TRUE,
    CONSTRAINT uq_service_input_fields UNIQUE (service_id, field_name),
    CONSTRAINT ck_service_input_fields_type CHECK (data_type IN ('TEXT', 'NUMBER'))
);
