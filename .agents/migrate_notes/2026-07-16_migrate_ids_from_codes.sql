-- Database Migration Script: Switch from Codes to IDs for SO and DO Transactions
-- Target Schema: scm_so_service
-- Date: 2026-07-16

-- 1. Update `so_transaction` schema
ALTER TABLE scm_so_service.so_transaction ADD COLUMN IF NOT EXISTS item_id BIGINT;
ALTER TABLE scm_so_service.so_transaction ADD COLUMN IF NOT EXISTS site_id BIGINT;
ALTER TABLE scm_so_service.so_transaction ADD COLUMN IF NOT EXISTS warehouse_id BIGINT;
ALTER TABLE scm_so_service.so_transaction ADD COLUMN IF NOT EXISTS lot_id BIGINT;
ALTER TABLE scm_so_service.so_transaction ADD COLUMN IF NOT EXISTS location_id BIGINT;

-- Drop old code columns
ALTER TABLE scm_so_service.so_transaction DROP COLUMN IF EXISTS item_code;
ALTER TABLE scm_so_service.so_transaction DROP COLUMN IF EXISTS site_code;
ALTER TABLE scm_so_service.so_transaction DROP COLUMN IF EXISTS warehouse_code;

-- Recreate Indexes for `so_transaction`
DROP INDEX IF EXISTS scm_so_service.idx_so_trans_item;
DROP INDEX IF EXISTS scm_so_service.idx_so_trans_site;
DROP INDEX IF EXISTS scm_so_service.idx_so_trans_warehouse;

CREATE INDEX IF NOT EXISTS idx_so_trans_item_id ON scm_so_service.so_transaction(company_id, item_id);
CREATE INDEX IF NOT EXISTS idx_so_trans_site_id ON scm_so_service.so_transaction(company_id, site_id);
CREATE INDEX IF NOT EXISTS idx_so_trans_warehouse_id ON scm_so_service.so_transaction(company_id, warehouse_id);


-- 2. Update `do_transaction` schema
ALTER TABLE scm_so_service.do_transaction ADD COLUMN IF NOT EXISTS item_id BIGINT;
ALTER TABLE scm_so_service.do_transaction ADD COLUMN IF NOT EXISTS site_id BIGINT;
ALTER TABLE scm_so_service.do_transaction ADD COLUMN IF NOT EXISTS warehouse_id BIGINT;
ALTER TABLE scm_so_service.do_transaction ADD COLUMN IF NOT EXISTS lot_id BIGINT;
ALTER TABLE scm_so_service.do_transaction ADD COLUMN IF NOT EXISTS location_id BIGINT;

-- Drop old code columns
ALTER TABLE scm_so_service.do_transaction DROP COLUMN IF EXISTS item_code;
ALTER TABLE scm_so_service.do_transaction DROP COLUMN IF EXISTS site_code;
ALTER TABLE scm_so_service.do_transaction DROP COLUMN IF EXISTS warehouse_code;

-- Recreate Indexes for `do_transaction`
DROP INDEX IF EXISTS scm_so_service.idx_do_trans_item;
DROP INDEX IF EXISTS scm_so_service.idx_do_trans_site;
DROP INDEX IF EXISTS scm_so_service.idx_do_trans_warehouse;

CREATE INDEX IF NOT EXISTS idx_do_trans_item_id ON scm_so_service.do_transaction(company_id, item_id);
CREATE INDEX IF NOT EXISTS idx_do_trans_site_id ON scm_so_service.do_transaction(company_id, site_id);
CREATE INDEX IF NOT EXISTS idx_do_trans_warehouse_id ON scm_so_service.do_transaction(company_id, warehouse_id);
