# SPEC — FR-013 / TASK-005888: Kiểm tra hạn mức tín dụng khi Lưu SO

**Service:** `scm-so-service` | **Branch:** `khoina` | **Date:** 2026-07-06
**Source:** FRD-GAP-FR013-TASK005888-CREDIT-LIMIT-CHECK.md

---

## 1. Objective

Khi Sales staff bấm **Lưu SO**, `scm-so-service` phải:
1. Gọi CRM để lấy thông tin hạn mức tín dụng của KH.
2. Nếu KH bật kiểm tra: quy đổi tổng tiền SO về tiền tệ hạn mức, so sánh với hạn mức còn lại.
3. Trả về PASS / WARNING / BLOCK để FE xử lý phù hợp.

**Target users:** Sales staff (tạo SO), Finance (config hạn mức KH trên CRM).

---

## 2. CRM Credit-Usage API — Đã resolve OD-001

**Endpoint:** `GET /xdp/crm/md-service-v3/account/{accountId}/credit-usage`

**Response schema (field mapping FRD → API):**

| FRD field | API field | Kiểu | Ghi chú |
|-----------|-----------|------|---------|
| `creditCheckRequired` | `checkCreditLimit` | Boolean | `null` = false |
| `creditLimitRemaining` | `remainingCredit` | BigDecimal | CRM đã tính sẵn |
| `creditLimitCurrency` | `currencyCode` | String | VD: `"USD"`, `"VND"` |
| `creditLimitAction` | `creditOverPolicy` | String | `"WARNING"` \| `"BLOCK"` |
| — | `usedCredit` | BigDecimal | Thông tin thêm, không dùng trong logic check |
| — | `creditLimit` | BigDecimal | Hạn mức gốc, không dùng trong logic check |

**Headers cần gửi:** `cid`, `uid`, `Authorization`, `key`
**Config key:** `nspace.service.crm.url` (thêm mới, tương tự `nspace.service.md.url`)

---

## 3. Flow tổng quan

```
POST /so  (user bấm Lưu)
   │
   ▼
SoSaveHandler
   │
   ▼
CreditLimitCheckService.check(customerId, soTotalAfterTax, soCurrency, context)
   │
   ├── Gọi CrmCreditClient.getCreditUsage(accountId)
   │      └── checkCreditLimit = false → return PASS (bỏ qua)
   │
   ├── checkCreditLimit = true
   │      ├── soCurrency == currencyCode → exchangeRate = 1
   │      └── soCurrency != currencyCode → gọi MDM Exchange Rate API
   │             └── không tìm thấy → throw BLOCK("Không tìm thấy tỷ giá...")
   │
   ├── convertedValue = soTotalAfterTax × exchangeRate  (BigDecimal HALF_UP)
   │
   └── convertedValue ≤ remainingCredit → PASS
       convertedValue > remainingCredit
           creditOverPolicy = WARNING → return WARNING + credit info
           creditOverPolicy = BLOCK   → throw BLOCK + credit info
```

---

## 4. API Contract — SO Save

### 4.1 Request (không đổi)
`POST /so` — payload SO hiện tại, thêm optional field:

```json
{
  "confirmCreditOverLimit": false
}
```
- `confirmCreditOverLimit = true`: FE gửi lại sau khi user bấm **Xác nhận** trên popup WARNING.

### 4.2 Response — PASS
HTTP 200, tạo SO bình thường.

### 4.3 Response — WARNING (HTTP 200 với status code riêng)
```json
{
  "code": "SO_CREDIT_WARNING",
  "success": false,
  "data": {
    "creditCheckStatus": "WARNING",
    "convertedValue": 150000000,
    "remainingCredit": 100000000,
    "overLimitAmount": 50000000,
    "creditLimitCurrency": "VND"
  }
}
```
FE nhận `SO_CREDIT_WARNING` → hiển thị popup xác nhận → gửi lại request với `confirmCreditOverLimit: true`.

### 4.4 Response — BLOCK (HTTP 422)
```json
{
  "code": "SO_CREDIT_BLOCK",
  "success": false,
  "message": "Đơn hàng vượt quá hạn mức tín dụng của KH",
  "data": {
    "creditCheckStatus": "BLOCK",
    "convertedValue": 150000000,
    "remainingCredit": 100000000,
    "overLimitAmount": 50000000,
    "creditLimitCurrency": "VND"
  }
}
```

---

## 5. Project Structure — Files cần tạo/sửa

```
service/src/main/java/com/xdp/so/
│
├── intergration/                         ← package hiện có
│   ├── CrmCreditClient.java              [NEW] Gọi CRM credit-usage API
│   └── MdmExchangeRateClient.java        [NEW] Gọi MDM tỷ giá (OD-002 cần confirm)
│
├── dto/
│   ├── crm/
│   │   └── CreditUsageDTO.java           [NEW] Map response CRM
│   └── response/
│       └── CreditCheckResult.java        [NEW] PASS/WARNING/BLOCK + số liệu
│
├── service/
│   └── CreditLimitCheckService.java      [NEW] Logic 3 bước
│
├── handler/transaction/so/
│   └── SoSaveHandler.java (hoặc SoService.java)  [MODIFY] Inject + gọi check trước save
│
└── model/
    └── SoCreditCheckLog.java             [NEW] Entity audit log (GAP-C05, Phase 2)

resources/
└── application-dev.yml                   [MODIFY] Thêm nspace.service.crm.url
```

---

## 6. Implementation Tasks

### TASK-1: CrmCreditClient + CreditUsageDTO
**AC:**
- `GET /xdp/crm/md-service-v3/account/{accountId}/credit-usage` gọi thành công
- Map đúng 4 fields: `checkCreditLimit`, `remainingCredit`, `currencyCode`, `creditOverPolicy`
- Timeout 3s; nếu timeout → throw `CreditCheckException("CRM timeout")`
- Config URL qua `nspace.service.crm.url`

### TASK-2: CreditLimitCheckService
**AC:**
- `check(customerId, soTotalAfterTax, soCurrency, context)` trả `CreditCheckResult`
- `checkCreditLimit = null/false` → `PASS` ngay, không gọi MDM
- Cùng tiền tệ → `exchangeRate = 1`
- Khác tiền tệ → gọi MDM; không tìm thấy → `BLOCK("Không tìm thấy tỷ giá...")`
- `convertedValue = soTotalAfterTax × exchangeRate` dùng `BigDecimal.HALF_UP`
- `convertedValue ≤ remainingCredit` → `PASS`
- `convertedValue > remainingCredit` AND `creditOverPolicy = WARNING` → `WARNING` + credit info
- `convertedValue > remainingCredit` AND `creditOverPolicy = BLOCK` → `BLOCK` + credit info

### TASK-3: Wire vào SO Save flow
**AC:**
- Trước khi `repo.save(soHeader)`: gọi `CreditLimitCheckService.check(...)`
- `PASS` → tiếp tục save bình thường
- `WARNING` → nếu request có `confirmCreditOverLimit = true` → tiếp tục; nếu không → return `SO_CREDIT_WARNING` response (không save)
- `BLOCK` → throw exception, không save

### TASK-4: MdmExchangeRateClient (stub trước khi OD-002 confirmed)
**AC:**
- Stub trả `Optional.empty()` (luôn không tìm thấy tỷ giá) để test flow BLOCK
- Config URL qua `nspace.service.mdm.exchange-rate.url` (placeholder)
- Khi MDM API ready: thay stub bằng real HTTP call

### TASK-5: Audit Log — so_credit_check_log (Phase 2)
**AC:**
- Bảng `so_credit_check_log` với fields: `soId`, `customerId`, `status`, `convertedValue`, `remainingCredit`, `overLimitAmount`, `confirmedBy`, `confirmedAt`, `creditLimitCurrency`
- Log sau mỗi kết quả: PASS, WARN-CONFIRMED, WARN-CANCELLED, BLOCK

---

## 7. Business Rules (tóm tắt)

| Rule | Mô tả |
|------|-------|
| BRU-001 | `remainingCredit` do CRM tính sẵn, SO chỉ đọc |
| BRU-004 | `convertedValue = soTotalAfterTax × exchangeRate` |
| BRU-005 | Cùng tiền tệ → `exchangeRate = 1`, bỏ qua MDM |
| BRU-007 | Trigger tại bấm Lưu, không real-time |
| BRU-008 | Không tìm thấy tỷ giá → luôn BLOCK (bất kể `creditOverPolicy`) |
| BRU-006 | `creditOverPolicy ∈ {WARNING, BLOCK}` — cấu hình per-KH trên CRM |

---

## 8. Open Decisions còn lại

| # | Câu hỏi | Mặc định tạm thời |
|---|---------|-------------------|
| **OD-002** | MDM Exchange Rate API path + schema? | Stub `Optional.empty()` đến khi confirm |
| **OD-003** | `remainingCredit` của CRM include SO đang tạo không? | Assume CRM đã exclude |
| **OD-004** | Tỷ giá ngày nào? | Assume tỷ giá mới nhất trên MDM |
| **OD-006** | CRM timeout → fail-open hay fail-close? | **Tạm fail-close (BLOCK)** — cần confirm |

---

## 9. Testing Strategy

```
Unit tests (JUnit 5 + Mockito):
  CreditLimitCheckService
    ├── checkCreditLimit=false → PASS (CRM không gọi MDM)
    ├── sameCurrency → PASS khi không vượt
    ├── sameCurrency → WARNING khi vượt + policy=WARNING
    ├── sameCurrency → BLOCK khi vượt + policy=BLOCK
    ├── differentCurrency → BLOCK khi MDM không trả tỷ giá
    ├── differentCurrency → PASS sau quy đổi không vượt
    └── BigDecimal precision: 0.5 unit, large amount

Integration tests:
  POST /so với mock CRM + MDM
    ├── PASS → SO saved
    ├── WARNING → 200 SO_CREDIT_WARNING, SO chưa save
    ├── WARNING + confirmCreditOverLimit=true → SO saved
    └── BLOCK → 422, SO không saved
```

---

## 10. Boundaries

| Loại | Quy tắc |
|------|---------|
| **Always** | Dùng `BigDecimal` cho mọi phép tính tiền tệ, `RoundingMode.HALF_UP` |
| **Always** | Timeout hard 3s cho CRM call, 3s cho MDM call |
| **Never** | SO service tự tính `creditLimitRemaining` từ lịch sử — chỉ đọc từ CRM |
| **Never** | Cache `remainingCredit` qua request — số dư thay đổi liên tục |
| **Ask first** | Thay đổi behavior khi CRM timeout (fail-open vs fail-close) — OD-006 chưa confirm |
| **Ask first** | Thay đổi `soTotalAfterTax` field name nếu khác với entity hiện tại |
