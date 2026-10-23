-- ─── SO: Tham chiếu số hóa đơn/chứng từ (màn hình chi tiết đơn bán hàng) ──────
-- DEV/QAS/BETA dùng ddl-auto=update nên Hibernate tự thêm cột; PROD (ddl-auto=none) chạy tay script này.

ALTER TABLE scm_so_service.so_header
    ADD COLUMN IF NOT EXISTS reference_document VARCHAR(255);
