# Migrate Data - Cập nhật Item Code, Warehouse Code, Site Code cho SO/DO Transactions

## 1. Mục đích
Cập nhật dữ liệu cho các cột mã code (`item_code`, `warehouse_code`, `site_code`) trong các bảng giao dịch `so_transaction` và `do_transaction` của dịch vụ Sales Order (`scm_so_service`) dựa trên các ID tương ứng (`item_id`, `warehouse_id`, `site_id`) bằng cách kết hợp thông tin danh mục từ dịch vụ Inventory (`scm_inv_service`).

Quy trình này hỗ trợ việc chuyển đổi và chuẩn hóa cấu trúc dữ liệu theo thiết kế dual-mode mới của hệ thống ERP.

## 2. Các bảng liên quan
* **Bảng đích (Target Tables)**: 
  * `scm_so_service.so_transaction`
  * `scm_so_service.do_transaction`
* **Bảng nguồn danh mục (Source Tables)**:
  * `scm_inv_service.item` (Danh mục hàng hóa)
  * `scm_inv_service.warehouse` (Danh mục kho hàng)
  * `scm_inv_service.site` (Danh mục nhà máy / site)

## 3. Script SQL Migrate Data

```sql
-- =============================================================================
-- 1. MIGRATION CHO BẢNG SO_TRANSACTION
-- =============================================================================

-- Cập nhật item_code từ item_id
UPDATE scm_so_service.so_transaction t
SET item_code = i.code
FROM scm_inv_service.item i
WHERE t.item_id = i.id 
  AND t.company_id = i.company_id
  AND t.item_code IS DISTINCT FROM i.code;

-- Cập nhật warehouse_code từ warehouse_id
UPDATE scm_so_service.so_transaction t
SET warehouse_code = w.code
FROM scm_inv_service.warehouse w
WHERE t.warehouse_id = w.id 
  AND t.company_id = w.company_id
  AND t.warehouse_code IS DISTINCT FROM w.code;

-- Cập nhật site_code từ site_id
UPDATE scm_so_service.so_transaction t
SET site_code = s.code
FROM scm_inv_service.site s
WHERE t.site_id = s.id 
  AND t.company_id = s.company_id
  AND t.site_code IS DISTINCT FROM s.code;


-- =============================================================================
-- 2. MIGRATION CHO BẢNG DO_TRANSACTION
-- =============================================================================

-- Cập nhật item_code từ item_id
UPDATE scm_so_service.do_transaction t
SET item_code = i.code
FROM scm_inv_service.item i
WHERE t.item_id = i.id 
  AND t.company_id = i.company_id
  AND t.item_code IS DISTINCT FROM i.code;

-- Cập nhật warehouse_code từ warehouse_id
UPDATE scm_so_service.do_transaction t
SET warehouse_code = w.code
FROM scm_inv_service.warehouse w
WHERE t.warehouse_id = w.id 
  AND t.company_id = w.company_id
  AND t.warehouse_code IS DISTINCT FROM w.code;

-- Cập nhật site_code từ site_id
UPDATE scm_so_service.do_transaction t
SET site_code = s.code
FROM scm_inv_service.site s
WHERE t.site_id = s.id 
  AND t.company_id = s.company_id
  AND t.site_code IS DISTINCT FROM s.code;
```

> [!NOTE]
> Điều kiện `t.item_code IS DISTINCT FROM i.code` (và các điều kiện code tương đương) giúp tối ưu hóa hiệu năng bằng cách chỉ cập nhật những dòng dữ liệu có sự thay đổi thực sự, tránh ghi đè thừa các dòng đã khớp mã code.
