# SCM Sales Order Service (scm-so-service) - Hướng dẫn cho AI Agents

> [!NOTE]
> **NHẬT KÝ THẢO LUẬN:** Ngoài tài liệu nghiệp vụ tĩnh này, hãy đọc các file nhật ký hội thoại hàng ngày trong thư mục [.agents/chats/](file:///D:/SOURCE_CODE/sicix-v3/erp/scm/scm-so-service/.agents/chats) để cập nhật nhật ký hội thoại hàng ngày, tiến trình thực hiện công việc và các quyết định nghiệp vụ mới nhất từ User.

---

## 1. Tổng quan hệ thống & Công nghệ (Tech Stack)

**scm-so-service** (Supply Chain Management - Sales Order Service) là dịch vụ chịu trách nhiệm quản lý quy trình bán hàng, từ lập đơn bán hàng (SO), tạo lệnh giao hàng (DO), theo dõi giao hàng thực tế (GI) đến phối hợp ghi nhận doanh thu bán hàng trong hệ thống ERP.

*   **Ngôn ngữ & Framework**: Java 21, Spring Boot (Spring MVC (Tomcat) và JPA).
*   **Quản lý mã nguồn**: Gradle (Dự án Multi-module: `sdk`, `service`, `condition`).
*   **Cơ sở dữ liệu**: PostgreSQL (Schema: `scm_so_service`), kết nối qua JPA và JDBC Connection thuần cho ghi batch.
*   **Messaging & Integration**: Kafka (dùng để đồng bộ dữ liệu sự kiện bán hàng, giao hàng với SO, INV, GL, Invoice, SAP).
*   **Caching & Locking**: Redis (lưu cấu hình cache và thực hiện distributed lock cho background jobs).
*   **NoSQL**: CouchDB (lưu trữ tài liệu/dữ liệu dạng document).
*   **Build & Deployment**: Hỗ trợ GraalVM Native Image (được cấu hình sẵn qua `bootBuildImage`), đóng gói bằng Docker và deploy qua Helm Chart lên Kubernetes.

---

## 2. Cấu trúc thư mục dự án (Project Modules)

Dự án được tổ chức thành 3 module Gradle chính:

1.  **`sdk`** (`com.xdp.scm_so.sdk`):
    *   Chứa các API, HTTP Client, DTO dùng chung, cấu trúc tìm kiếm (`search`), cùng các định nghĩa hằng số hệ thống.
    *   Được build thành thư viện `scm-so-sdk` để các microservices khác (`scm-inv-service`, `scm-po-service`...) import và sử dụng.
2.  **`service`** (`com.xdp.so`):
    *   Chứa mã nguồn triển khai nghiệp vụ chi tiết của Sales Order Service.
    *   Cấu trúc các package bên trong `service/src/main/java/com/xdp/so`:
        *   `controller`: Cung cấp các REST API endpoint.
        *   `model`: Các thực thể JPA chính đại diện cho các bảng dữ liệu bán hàng.
        *   `repository`: Chứa Spring Data JPA Repositories và thư mục `custom` xử lý ghi batch hiệu năng cao qua JDBC Connection thuần (`XDPBaseBatchSaver`).
        *   `service`: Lớp xử lý nghiệp vụ trung gian.
        *   `handler/transaction`: Bộ xử lý nghiệp vụ chính khi duyệt/xử lý chứng từ bán hàng:
            *   `so`: Sales Order - Đơn bán hàng (`SoTransactionBusiness`, `SoTransactionHandler`).
            *   `gi_do`: Goods Issue / Delivery Order - Phiếu xuất kho / Lệnh giao hàng (`DoTransactionBusiness`, `DoTransactionHandler`).
        *   `event` & `sync`: Nơi lắng nghe các Kafka topics và xử lý đồng bộ chứng từ.
3.  **`condition`**:
    *   Submodule xử lý các điều kiện hoặc công thức tính toán nâng cao (ví dụ: FORMULA).

---

## 3. Thực thể dữ liệu chính (Core Data Models)

*   **`SoHeader` & `SoDetail`**: Lưu thông tin chung và các dòng chi tiết của Đơn bán hàng (SO).
*   **`DoHeader` & `DoDetail`**: Lưu thông tin chung và chi tiết của Lệnh giao hàng / Phiếu xuất kho (Delivery Order).
*   **`SoTransaction` & `DoTransaction`**: Quản lý lịch sử và các phiên bản giao dịch, trạng thái phê duyệt của SO/DO.
*   **`ItemWarehouseAllocation` (bên INV)**: SO/DO Service giao tiếp với INV Service để giữ chỗ trước lượng hàng tồn kho (`AllocationState.HOLD`) nhằm đảm bảo hàng không bị xuất cho đơn khác.
*   **`RefUsage`**: Lưu trữ và quản lý vết sử dụng số lượng (ví dụ: SO được tham chiếu bởi DO nào, số lượng đã giao bao nhiêu).

---

## 4. Quy trình nghiệp vụ chính

### Luồng Đặt hàng -> Giữ hàng -> Xuất kho
1.  Tạo và duyệt Đơn bán hàng (SO). Nếu cấu hình tự động giữ hàng, SO Service gọi INV Service giữ trước tồn kho (`ItemWarehouseAllocation`).
2.  Lập Lệnh giao hàng (DO) kế thừa từ SO.
3.  Thực xuất kho (GI): SO Service đẩy sự kiện xuất kho sang Kafka.
4.  INV Service lắng nghe topic `scm-inv-service-sync-so-test` để tạo phiếu xuất kho thực tế (`GI-SO`), giải phóng lượng giữ hàng và khấu trừ trực tiếp `onHand` cùng `available` trong `ItemWarehouse`.
5.  Số lượng thực xuất được cập nhật ngược về SO qua `RefUsageSoProcessor`.

### Tích hợp SAP (SAP SO Push)
*   **Đẩy dữ liệu SO sang SAP**: Hỗ trợ đẩy Sales Order sang hệ thống SAP để đồng bộ trạng thái bán hàng.
*   **Cập nhật trạng thái từ SAP**: Đăng ký `SapSoStatusListener` để lắng nghe topic `scm-so-service-sap-so-status` nhằm consume cập nhật trạng thái SAP SO và lưu vào trường `so_transaction.sap_status` (theo yêu cầu nghiệp vụ BA mục 21).
*   **Resolve Site/Warehouse**: Hỗ trợ tự động phân giải (resolve) site/warehouse từ MDM cho các inbound items từ SAP và các dòng code tương ứng.

### Cấu hình Công thức (FORMULA V2)
*   Hỗ trợ chế độ dual-mode join-key `itemId`/`itemCode` khi kết nối dữ liệu công thức, giúp hệ thống hoạt động linh hoạt với cả mã hàng và ID hàng hóa.

---

## 5. Thiết kế tối ưu hóa & Tác vụ ngầm (Optimization & Jobs)

### Ghi Batch hiệu năng cao (`XDPBaseBatchSaver`)
*   Sử dụng kết nối JDBC (`Connection`) trực tiếp và cơ chế `addBatch()` / `executeBatch()` của `PreparedStatement` nhằm phân tách dữ liệu cần `INSERT` và `UPDATE` để ghi trực tiếp xuống database theo từng lô (`batchSize`). Quy tắc thiết kế này thống nhất trên toàn bộ các microservices ERP backend của hệ thống.

### Cơ chế Tự động Đồng bộ (Sync)
*   Sử dụng Kafka để lắng nghe và đồng bộ dữ liệu phi đồng bộ giữa các dịch vụ SCM (Inventory, Sales Order, Purchase Order, General Ledger).
*   CouchDB được sử dụng để đồng bộ và lưu trữ các bản in chứng từ dạng tài liệu/JSON phục vụ kết xuất nhanh.

---

## 6. Quản lý Migrate Data & Schema Updates
*   Dự án sử dụng cơ chế `spring.jpa.hibernate.ddl-auto: update` cho môi trường phát triển (DEV) để tự động cập nhật schema.
*   Trong quá trình phát triển, các thay đổi về Schema (DDL) hoặc dữ liệu Migrate (DML) phải được ghi chép lại tại thư mục [.agents/migrate_notes/](file:///D:/SOURCE_CODE/sicix-v3/erp/scm/scm-so-service/.agents/migrate_notes) dưới dạng file markdown theo phiên bản hoặc ngày tháng để phục vụ deploy trên Production (PROD) nơi `ddl-auto` bị tắt và Flyway được cấu hình thủ công.

---

## 7. Lệnh nhanh cho AI (AI Shortcuts)

*   **Lệnh `!sync-git`**: Khi User nhập `!sync-git`, AI bắt buộc phải thực hiện quy trình sau (đã được định nghĩa chi tiết trong skill `sync_git`):
    1.  Chạy lệnh Git để phân tích tối đa 5 commits mới nhất của các thành viên khác trong nhóm.
    2.  Xác định các thay đổi quan trọng về nghiệp vụ, API, cấu trúc bảng dữ liệu hoặc logic tính toán.
    3.  Cập nhật trực tiếp các thông tin nghiệp vụ mới này vào các mục tương ứng trong file `.agents/AGENTS.md` và `AGENTS.md` (ở root).
    4.  Tự động tạo hoặc ghi nhận nhật ký ngày hôm nay vào thư mục `.agents/chats/` để lưu vết lịch sử đồng bộ.
