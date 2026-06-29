---
name: sync_git
description: Tự động chạy git log và git diff để phân tích các commit mới, cập nhật tài liệu nghiệp vụ và ghi nhận lịch sử chat hàng ngày.
---

# Hướng dẫn Đồng bộ Git (sync_git)

Khi người dùng nhập lệnh `!sync-git` hoặc khi bạn cần đồng bộ hóa các thay đổi mới nhất từ các thành viên khác trong nhóm, hãy thực hiện theo quy trình sau:

## 1. Thu thập dữ liệu Git
Chạy các lệnh sau thông qua công cụ dòng lệnh (terminal):
*   `git log -n 5 --oneline`: Xem tối đa 5 commits mới nhất để biết tổng quan các thay đổi.
*   `git diff HEAD~5 HEAD`: Phân tích chi tiết mã nguồn thay đổi trong 5 commits này. Nếu số lượng commit thực tế ít hơn 5 hoặc bạn muốn so sánh với một nhánh cụ thể (ví dụ `origin/dev`), hãy điều chỉnh số lượng hoặc tham số phù hợp (ví dụ `git diff HEAD~1 HEAD` hoặc `git diff origin/dev...HEAD`).

## 2. Phân tích Thay đổi Nghiệp vụ
Phân tích các file thay đổi để xác định:
*   **API thay đổi**: Có endpoint mới nào được thêm không? DTO nào được cập nhật?
*   **Database Schema / Migration**: Thực thể JPA (`@Entity`) nào thay đổi? Có trường mới nào được thêm vào hay không?
*   **Logic tính toán & Nghiệp vụ**: Các logic xử lý giao dịch SO, DO, Allocation, SAP Integration có thay đổi không?
*   **Kafka Events**: Có topic nào mới được subscribe hoặc publish không?

## 3. Cập nhật Tài liệu Nghiệp vụ (.agents/AGENTS.md và AGENTS.md ở root)
*   Cập nhật các thông tin nghiệp vụ mới tìm được vào các mục tương ứng trong file `.agents/AGENTS.md` và `AGENTS.md` (ở root) để đảm bảo các AI Agent tiếp theo luôn có thông tin mới nhất.
*   Nếu có migrate data hoặc thay đổi cấu trúc bảng, ghi nhận vào mục **Migrate Data & Schema Updates** trong file `.agents/AGENTS.md` hoặc tạo file ghi chú trong `.agents/migrate_notes/`.

## 4. Ghi nhận Nhật ký Hằng ngày (.agents/chats/)
*   Tự động tạo hoặc cập nhật file nhật ký cho ngày hôm nay tại đường dẫn `.agents/chats/YYYY-MM-DD.md` (thay YYYY-MM-DD bằng ngày hiện tại, ví dụ `2026-06-29.md`).
*   **Nội dung file nhật ký bao gồm**:
    *   **Tiêu đề**: Nhật ký Thảo luận - Ngày DD/MM/YYYY
    *   **Nội dung thảo luận & Tác vụ đã thực hiện**: Các commit đã phân tích, các thay đổi vừa được cập nhật vào tài liệu.
    *   **Trạng thái hiện tại**: Trạng thái của mã nguồn và các lưu ý cho bước phát triển tiếp theo.
