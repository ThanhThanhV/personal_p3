-- =============================================================================
-- MIGRATION SCRIPT: UPDATE CODES FROM IDS FOR SO/DO TRANSACTIONS
-- DATE: 2026-06-29
-- TARGET SCHEMA: scm_so_service
-- SOURCE SCHEMA: scm_inv_service
-- =============================================================================

-- -----------------------------------------------------------------------------
-- 1. UPDATE FOR SO_TRANSACTION
-- -----------------------------------------------------------------------------

-- Update item_code based on item_id
UPDATE scm_so_service.so_transaction t
SET item_code = i.code
FROM scm_inv_service.item i
WHERE t.item_id = i.id 
  AND t.company_id = i.company_id
  AND t.item_code IS DISTINCT FROM i.code;

-- Update warehouse_code based on warehouse_id
UPDATE scm_so_service.so_transaction t
SET warehouse_code = w.code
FROM scm_inv_service.warehouse w
WHERE t.warehouse_id = w.id 
  AND t.company_id = w.company_id
  AND t.warehouse_code IS DISTINCT FROM w.code;

-- Update site_code based on site_id
UPDATE scm_so_service.so_transaction t
SET site_code = s.code
FROM scm_inv_service.site s
WHERE t.site_id = s.id 
  AND t.company_id = s.company_id
  AND t.site_code IS DISTINCT FROM s.code;

-- -----------------------------------------------------------------------------
-- 2. UPDATE FOR DO_TRANSACTION
-- -----------------------------------------------------------------------------

-- Update item_code based on item_id
UPDATE scm_so_service.do_transaction t
SET item_code = i.code
FROM scm_inv_service.item i
WHERE t.item_id = i.id 
  AND t.company_id = i.company_id
  AND t.item_code IS DISTINCT FROM i.code;

-- Update warehouse_code based on warehouse_id
UPDATE scm_so_service.do_transaction t
SET warehouse_code = w.code
FROM scm_inv_service.warehouse w
WHERE t.warehouse_id = w.id 
  AND t.company_id = w.company_id
  AND t.warehouse_code IS DISTINCT FROM w.code;

-- Update site_code based on site_id
UPDATE scm_so_service.do_transaction t
SET site_code = s.code
FROM scm_inv_service.site s
WHERE t.site_id = s.id 
  AND t.company_id = s.company_id
  AND t.site_code IS DISTINCT FROM s.code;
