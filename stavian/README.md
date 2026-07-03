# Module `stavian`

Module Gradle riêng cho các tính năng **đặc thù khách hàng Stavian**, extend từ Core (`service`/`sdk`).
Quyết định kiến trúc: [DINH-HUONG-KY-THUAT-MODULE-CORE-STAVIAN.md](../../docs/ba-erp-scm-upgrade/DINH-HUONG-KY-THUAT-MODULE-CORE-STAVIAN.md).

## Code mẫu trong module này

`StaSoHeaderExt` (entity) + DTO + repository + service + controller — ví dụ đầy đủ cho field
Stavian-specific của `SoHeader` (broker, consignee, delivery address — theo GAP-010/FR-007).
**Copy bộ 5 file này** (`model/`, `dto/request|response/`, `repository/`, `service/`, `controller/`)
làm khung khi code entity Stavian mới khác.

## Quy ước bắt buộc khi thêm entity mới vào module này

1. **Tên bảng:** prefix `sta_` — ví dụ `sta_po_header_ext`, `sta_so_type_ext`.
2. **Liên kết tới entity Core:** dùng field FK thuần (`Long xxxId`), **KHÔNG dùng** `@ManyToOne`/`@OneToOne`
   sang entity của module `service`. Lý do ở mục "Vì sao không import trực tiếp từ `service`" dưới đây.
3. **Composite key:** `@IdClass(com.xdp.so.stavian.model.Identity.class)` + `@Id private Long id` (Snowflake),
   giống convention `Identity` ở `service`, nhưng dùng bản local trong package này.
4. **Constants/Permission:** dùng `StavianConstants`/`StavianPermission` cục bộ trong package
   `com.xdp.so.stavian.utils`, không import `com.xdp.so.utils.ApplicationConstants`/`ApplicationPermission`.
5. **Controller path:** prefix `/stavian/...` để không đụng route của Core.

## Vì sao không import trực tiếp từ `service`?

`service/build.gradle` có `implementation project(":stavian")` — nghĩa là `service` phụ thuộc `stavian`.
Nếu `stavian` lại import ngược một class nằm trong `service` (ví dụ `com.xdp.so.model.Identity`,
`com.xdp.so.utils.ApplicationConstants`, hay JPA entity `SoHeader`), Gradle sẽ báo lỗi circular
dependency (`stavian` → `service` → `stavian`). Vì vậy:

- Các class dùng chung thật sự cần ở cả 2 chiều (DTO, constant, enum) nên đưa lên `sdk` (module cả
  `service` và `stavian` đều depend được), KHÔNG duplicate ở `stavian` nếu có thể tránh.
- Những gì chỉ là convention nội bộ (Identity, Constants, Permission) thì chấp nhận duplicate nhỏ
  trong `com.xdp.so.stavian.*` như đã làm ở bộ code mẫu này.
- Khi `service` cần đọc dữ liệu Stavian (ví dụ hiển thị `brokerCustomerId` trên màn SO), gọi qua
  `StaSoHeaderExtService` (vì `service` depend được vào `stavian`) — chiều ngược lại thì không.

## Việc CHƯA quyết định (xem Open Question #2 trong tài liệu định hướng kỹ thuật)

Cơ chế "extend Core" ở mức cao hơn (override behavior của Core service, không chỉ thêm field) —
ví dụ Stavian cần hành vi khác Core khi tạo SO (theo GAP-013/GAP-014 sau này) — **chưa được chốt**
(JPA inheritance / Spring `@ConditionalOnProperty` / override bean `@Primary`). Code mẫu trong
module này CHỈ giải quyết phần "thêm field/bảng riêng", chưa giải quyết phần "override logic".
Khi câu hỏi #2 có câu trả lời, cập nhật lại hướng dẫn này.
