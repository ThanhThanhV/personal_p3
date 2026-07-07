-- FR-013 / TASK-005888: Credit Limit Check khi Lưu SO
-- Run on: DEV, QAS, PROD (scm_so_service schema)

-- TASK-0: thêm customer_id vào so_header
ALTER TABLE scm_so_service.so_header
    ADD COLUMN IF NOT EXISTS customer_id BIGINT;

CREATE INDEX IF NOT EXISTS so_header_customer_id_idx
    ON scm_so_service.so_header (customer_id);

-- Phase 2 (TASK-5): audit log bảng so_credit_check_log
-- Chạy sau khi Phase 1 stable
CREATE TABLE IF NOT EXISTS scm_so_service.so_credit_check_log (
    id                   BIGINT        NOT NULL PRIMARY KEY,
    company_id           BIGINT        NOT NULL,
    so_id                BIGINT,
    customer_id          BIGINT        NOT NULL,
    status               VARCHAR(30)   NOT NULL,
    -- PASS | WARNING-CONFIRMED | WARNING-CANCELLED | BLOCK
    converted_value      NUMERIC(30,4),
    remaining_credit     NUMERIC(30,4),
    over_limit_amount    NUMERIC(30,4),
    credit_limit_currency VARCHAR(10),
    block_reason         TEXT,
    confirmed_by         VARCHAR(50),
    confirmed_at         TIMESTAMPTZ,
    create_date          TIMESTAMPTZ   DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS so_credit_check_log_so_id_idx
    ON scm_so_service.so_credit_check_log (so_id);
CREATE INDEX IF NOT EXISTS so_credit_check_log_customer_idx
    ON scm_so_service.so_credit_check_log (company_id, customer_id);
