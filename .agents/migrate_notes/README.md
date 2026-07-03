# Hướng dẫn Quản lý Dữ liệu Di chuyển (Migrate Data) & Cập nhật Schema

Thư mục này dùng để lưu trữ các thông tin chi tiết về sự thay đổi của cơ sở dữ liệu và các script migrate data trong quá trình phát triển dự án `scm-so-service`.

## Quy trình ghi nhận:
1. Mỗi khi có thay đổi về schema (thêm cột, sửa kiểu dữ liệu, thêm bảng mới...) hoặc có script migrate dữ liệu, hãy tạo một file ghi chú mới có định dạng: `YYYY-MM-DD_short_description.md`.
2. Nội dung file ghi chú cần có:
   * **Mục đích**: Lý do thay đổi schema hoặc di chuyển dữ liệu.
   * **Script SQL**: Các câu lệnh SQL DDL hoặc DML cụ thể.
   * **Thông tin Kafka (nếu có)**: Các event/topic cần trigger để đồng bộ lại dữ liệu cũ.
3. Khi deploy lên các môi trường (QAS, PROD) nơi `ddl-auto` bị tắt, người vận hành (DevOps/DBA) sẽ sử dụng các script trong thư mục này để cập nhật cơ sở dữ liệu thủ công hoặc chuyển đổi nó thành script migration chính thức.
