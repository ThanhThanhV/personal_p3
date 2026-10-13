-- ─── SO: Tab "Thông tin giao hàng" ──────────────────────────────────────────
-- Bảng so_delivery_info: 1-1 với so_header (unique company_id + so_header_id).
-- DEV/QAS/BETA dùng ddl-auto=update nên Hibernate tự tạo; PROD (ddl-auto=none) chạy tay script này.

CREATE TABLE IF NOT EXISTS scm_so_service.so_delivery_info (
    id                     BIGINT          NOT NULL PRIMARY KEY,
    so_header_id           BIGINT          NOT NULL,
    delivery_condition     VARCHAR(500),
    warehouse_id           BIGINT,
    warehouse_code         VARCHAR(100),
    delivery_address_id    BIGINT,
    delivery_address_code  VARCHAR(100),
    invoice_address        VARCHAR(1000),
    shipping_method_id     BIGINT,
    shipping_method_code   VARCHAR(100),
    company_id             BIGINT,
    status                 INT             DEFAULT 1,
    version                BIGINT,
    create_by              VARCHAR(255),
    update_by              VARCHAR(255),
    create_date            TIMESTAMPTZ,
    modified_date          TIMESTAMPTZ
);

CREATE UNIQUE INDEX IF NOT EXISTS so_delivery_info_unique
    ON scm_so_service.so_delivery_info (company_id, so_header_id);

-- ─── DO: Tab "Thông tin giao hàng" ──────────────────────────────────────────
-- Bảng do_delivery_info: N dòng / 1 do_header. Dòng thừa hưởng từ so_delivery_info được gom theo
-- địa chỉ giao + kho xuất + điều kiện giao hàng; source_so_codes = các SO đã gom vào dòng.

CREATE TABLE IF NOT EXISTS scm_so_service.do_delivery_info (
    id                     BIGINT          NOT NULL PRIMARY KEY,
    do_header_id           BIGINT          NOT NULL,
    line_no                INT,
    delivery_condition     VARCHAR(500),
    warehouse_id           BIGINT,
    warehouse_code         VARCHAR(100),
    delivery_address_id    BIGINT,
    delivery_address_code  VARCHAR(100),
    invoice_address        VARCHAR(1000),
    shipping_method_id     BIGINT,
    shipping_method_code   VARCHAR(100),
    inherited              BOOLEAN         NOT NULL DEFAULT FALSE,
    source_so_codes        JSONB,
    company_id             BIGINT,
    status                 INT             DEFAULT 1,
    version                BIGINT,
    create_by              VARCHAR(255),
    update_by              VARCHAR(255),
    create_date            TIMESTAMPTZ,
    modified_date          TIMESTAMPTZ
);

CREATE INDEX IF NOT EXISTS do_delivery_info_idx_header
    ON scm_so_service.do_delivery_info (company_id, do_header_id);

-- ─── DO: Phương tiện & Lái xe (tab Thông tin chung) ─────────────────────────
-- Bảng do_transport_info: 1-1 với do_header. driver/vehicle lấy từ MDM (md/driver, md/vehicle).

CREATE TABLE IF NOT EXISTS scm_so_service.do_transport_info (
    id                     BIGINT          NOT NULL PRIMARY KEY,
    do_header_id           BIGINT          NOT NULL,
    driver_id              BIGINT,
    driver_code            VARCHAR(100),
    vehicle_id             BIGINT,
    vehicle_code           VARCHAR(100),
    company_id             BIGINT,
    status                 INT             DEFAULT 1,
    version                BIGINT,
    create_by              VARCHAR(255),
    update_by              VARCHAR(255),
    create_date            TIMESTAMPTZ,
    modified_date          TIMESTAMPTZ
);

CREATE UNIQUE INDEX IF NOT EXISTS do_transport_info_unique
    ON scm_so_service.do_transport_info (company_id, do_header_id);
