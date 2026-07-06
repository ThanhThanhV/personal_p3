# FR-013 — FE API Contract: Credit Limit Check khi Lưu SO

**Service:** `scm-so-service` | **Endpoint:** `POST /so-header/create` | **Date:** 2026-07-06

---

## 1. Cơ chế confirm sau WARNING

**Resend Save với flag `confirmCreditOverLimit: true`** — không có endpoint riêng.

```
POST /so-header/create
{
  "header": { ... },
  "item": [...],
  "confirmCreditOverLimit": true
}
```

**Flow:**
1. FE gọi `POST /so-header/create` (lần 1 — `confirmCreditOverLimit` mặc định `false`)
2. Nhận HTTP 200 + `creditCheckStatus: "WARNING"` → hiển thị popup xác nhận
3. User bấm **Xác nhận** → FE gọi lại **đúng request cũ**, chỉ thêm `confirmCreditOverLimit: true`
4. Nhận HTTP 200 bình thường — SO được tạo, navigate to SO detail
5. User bấm **Hủy** → đóng popup, không gọi lại API

---

## 2. Response Schema

### 2.1 PASS — HTTP 200

SO được tạo thành công. Không có field `creditCheckStatus`.

```json
{
  "header": {
    "id": 123456789,
    "code": "SO-2026-001",
    "status": 0
  },
  "item": { ... }
}
```

**FE action:** navigate to SO detail.

---

### 2.2 WARNING — HTTP 200 (SO chưa được tạo)

```json
{
  "creditCheckStatus": "WARNING",
  "convertedValue": 150000000,
  "remainingCredit": 100000000,
  "overLimitAmount": 50000000,
  "creditLimitCurrency": "VND",
  "header": null,
  "item": null
}
```

**FE action:** hiển thị popup xác nhận với số liệu cụ thể.

Gợi ý message popup:
> *"Đơn hàng vượt hạn mức tín dụng **50,000,000 VND** (còn lại: 100,000,000 VND). Bạn có muốn tiếp tục không?"*

Nút: **[Xác nhận]** → resend với `confirmCreditOverLimit: true` | **[Hủy]** → đóng popup

---

### 2.3 BLOCK — HTTP 422 (SO không được tạo)

```json
{
  "creditCheckStatus": "BLOCK",
  "convertedValue": 150000000,
  "remainingCredit": 100000000,
  "overLimitAmount": 50000000,
  "creditLimitCurrency": "VND",
  "header": null,
  "item": null
}
```

**FE action:** hiển thị inline error, không cho retry.

---

### 2.4 BLOCK do không tìm thấy tỷ giá — HTTP 422

Xảy ra khi tiền tệ SO khác tiền tệ hạn mức và MDM chưa có tỷ giá tương ứng.

```json
{
  "creditCheckStatus": "BLOCK",
  "convertedValue": null,
  "remainingCredit": null,
  "overLimitAmount": null,
  "creditLimitCurrency": null,
  "header": null,
  "item": null
}
```

**FE action:** fallback message — *"Không thể kiểm tra hạn mức tín dụng. Vui lòng thử lại."*

---

## 3. Detect Logic (FE pseudocode)

```javascript
async function saveSO(payload, confirmOverLimit = false) {
  const res = await api.post('/so-header/create', {
    ...payload,
    confirmCreditOverLimit: confirmOverLimit
  });

  if (res.status === 200) {
    if (res.body.creditCheckStatus === 'WARNING') {
      // Hiển thị popup confirm
      const confirmed = await showCreditWarningDialog({
        overLimitAmount: res.body.overLimitAmount,
        remainingCredit: res.body.remainingCredit,
        currency:        res.body.creditLimitCurrency
      });

      if (confirmed) {
        return saveSO(payload, true); // Resend với confirm=true
      }
      // User hủy — không làm gì thêm
      return null;
    }

    // PASS — SO tạo thành công
    navigate(`/so/${res.body.header.id}`);
    return res.body;
  }

  if (res.status === 422 && res.body.creditCheckStatus === 'BLOCK') {
    const msg = res.body.overLimitAmount
      ? `Đơn hàng vượt hạn mức tín dụng ${formatCurrency(res.body.overLimitAmount, res.body.creditLimitCurrency)}`
      : 'Không thể kiểm tra hạn mức tín dụng. Vui lòng thử lại.';
    showInlineError(msg);
    return null;
  }

  // Các lỗi khác (400, 500...)
  handleGenericError(res);
}
```

---

## 4. Bảng fields response

| Field | Kiểu | PASS | WARNING | BLOCK |
|-------|------|------|---------|-------|
| `creditCheckStatus` | String | *(không có)* | `"WARNING"` | `"BLOCK"` |
| `convertedValue` | Number | *(không có)* | Số dương | Số dương hoặc `null` |
| `remainingCredit` | Number | *(không có)* | Số dương | Số dương hoặc `null` |
| `overLimitAmount` | Number | *(không có)* | Số dương | Số dương hoặc `null` |
| `creditLimitCurrency` | String | *(không có)* | `"VND"` / `"USD"` | String hoặc `null` |
| `header.id` | Long | ✅ SO ID | `null` | `null` |
| HTTP status | — | 200 | 200 | **422** |

---

## 5. Lưu ý

- **Không tạo endpoint riêng** cho confirm — chỉ resend request gốc với `confirmCreditOverLimit: true`
- FE detect WARNING bằng **body field** (`creditCheckStatus`), không phải HTTP status (vì cả PASS và WARNING đều là 200)
- FE detect BLOCK bằng **HTTP 422** — không cần đọc body để biết là BLOCK
- `overLimitAmount` = `convertedValue - remainingCredit` (đã tính sẵn ở BE)
- Nếu `overLimitAmount = null` → không hiển thị số liệu, dùng generic error message
