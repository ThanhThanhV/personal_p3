-- ─── FR-006 / TASK-005878: Loại mặt hàng trên Loại đơn bán hàng ──────────────
-- Bảng mở rộng SoType cho tenant Stavian.
-- so_type_code: code của SoType (SoHeaderDTO.type = code), unique per-company.
-- item_category_ids: JSONB array of Long — danh sách category được phép; null/[] = không giới hạn.

CREATE TABLE IF NOT EXISTS scm_so_service.sta_so_type_ext (
    id                BIGINT          NOT NULL PRIMARY KEY,
    so_type_code      VARCHAR(100)    NOT NULL,
    company_id        BIGINT          NOT NULL,
    item_category_ids JSONB,
    status            INT             DEFAULT 1,
    create_by         VARCHAR(50),
    update_by         VARCHAR(50),
    create_date       TIMESTAMPTZ,
    modified_date     TIMESTAMPTZ,
    CONSTRAINT sta_so_type_ext_uniq UNIQUE (so_type_code, company_id)
);

CREATE INDEX IF NOT EXISTS sta_so_type_ext_company_idx
    ON scm_so_service.sta_so_type_ext (company_id);

-- ─── company_module_config (dùng chung cho SO service) ─────────────────────────
-- Ánh xạ companyId → moduleCode ("CORE" | "STAVIAN"). Default khi không có row = "CORE".

CREATE TABLE IF NOT EXISTS scm_so_service.company_module_config (
    id            BIGINT          NOT NULL PRIMARY KEY,
    company_id    BIGINT          NOT NULL,
    module_code   VARCHAR(30)     NOT NULL,
    status        INT             DEFAULT 1,
    create_by     VARCHAR(50),
    update_by     VARCHAR(50),
    create_date   TIMESTAMPTZ,
    modified_date TIMESTAMPTZ,
    CONSTRAINT company_module_config_uniq UNIQUE (company_id)
);
