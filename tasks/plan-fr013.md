# Plan — FR-013 / TASK-005888: Credit Limit Check khi Lưu SO

**Service:** `scm-so-service` | **Branch:** `khoina` | **Date:** 2026-07-06
**Spec:** `tasks/SPEC-FR013-CREDIT-LIMIT-CHECK.md`

---

## Dependency Graph

```
TASK-0: customerId field (SoHeader + SoHeaderDTO)
    │
    ▼
TASK-1: CrmCreditClient + CreditUsageDTO
    │
    ├──► TASK-2: CreditLimitCheckService (engine)
    │         │
    │         ├──► TASK-4: MdmExchangeRateClient (stub)
    │         │
    │         └──► TASK-3: Wire vào createV2 / updateV2
    │                        │
    │                        └──► TASK-5: Audit log (Phase 2)
    │
    └──► TASK-6: Config + Migration SQL
```

---

## TASK-0 — Thêm `customerId` vào SoHeader (Blocker)

**Vấn đề:** CRM API cần `accountId` (Long), nhưng `SoHeader` chỉ có `customerCode` (String).
Không có cách map từ code → id trong SO service hiện tại.

**Approach:** Thêm field `customerId Long` vào `SoHeader` entity và `SoHeaderDTO`.
FE đã có `customerId` khi user chọn KH — chỉ cần pass thêm field này.

**Files:**
- `model/SoHeader.java` — thêm `Long customerId`
- `dto/SoHeaderDTO.java` — thêm `Long customerId`
- Migration SQL: `ALTER TABLE scm_so_service.so_header ADD COLUMN IF NOT EXISTS customer_id BIGINT`

**AC:**
- `POST /so` với `header.customerId = 656251954568192` → field được lưu vào DB
- `GET /so/{id}` → response có `customerId`
- `customerId` nullable — SO cũ không có không bị lỗi

---

## TASK-1 — CrmCreditClient + CreditUsageDTO

**Pattern:** Theo `MasterDataService` — dùng `HttpUtils.internalGetRequest`, config URL qua `@Value`.

**Files:**
- `intergration/CrmCreditClient.java` [NEW]
- `dto/crm/CreditUsageDTO.java` [NEW]
- `application-dev.yml` — thêm `nspace.service.crm` block

**CreditUsageDTO fields (map từ CRM API):**
```java
Long accountId;
Boolean checkCreditLimit;     // creditCheckRequired
BigDecimal remainingCredit;   // creditLimitRemaining
String currencyCode;          // creditLimitCurrency
String creditOverPolicy;      // WARNING | BLOCK
```

**CrmCreditClient:**
```java
// GET {crm.url}/crm/md-service-v3/account/{accountId}/credit-usage
Optional<CreditUsageDTO> getCreditUsage(RequestContext ctx, Long accountId)
// timeout: 3s; nếu exception → throw CreditCheckException
```

**Config thêm vào application-dev.yml:**
```yaml
nspace:
  service:
    crm:
      headers: '{"key":"${API_KEY}","cid":0,"uid":"system"}'
      url: ${ROUTE_CONTEXT}/crm/md-service-v3
```

**AC:**
- `getCreditUsage(ctx, 656251954568192)` gọi đúng URL, map đủ 5 fields
- Timeout 3s: nếu `> 3s` → throw `CreditCheckException("CRM timeout: ...")`
- CRM trả `success=false` → throw `CreditCheckException`

---

## TASK-2 — CreditLimitCheckService (Business Engine)

**File:** `service/CreditLimitCheckService.java` [NEW]

**Method:**
```java
CreditCheckResult check(RequestContext ctx, Long customerId,
                        BigDecimal soTotalAfterTax, String soCurrency)
```

**CreditCheckResult:**
```java
enum Status { PASS, WARNING, BLOCK }
Status status;
BigDecimal convertedValue;
BigDecimal remainingCredit;
BigDecimal overLimitAmount;   // convertedValue - remainingCredit (null nếu PASS)
String creditLimitCurrency;
String blockReason;           // null nếu PASS/WARNING
```

**Logic:**
1. Gọi `CrmCreditClient.getCreditUsage(ctx, customerId)`
2. `checkCreditLimit == null || false` → return `PASS`
3. `soCurrency == currencyCode` → `rate = 1`; ngược lại → gọi `MdmExchangeRateClient`
4. MDM trả empty → return `BLOCK("Không tìm thấy tỷ giá quy đổi để kiểm tra hạn mức")`
5. `convertedValue = soTotalAfterTax.multiply(rate)` — `BigDecimal.HALF_UP`, scale 2
6. `convertedValue <= remainingCredit` → PASS
7. `creditOverPolicy == WARNING` → WARNING + credit info
8. `creditOverPolicy == BLOCK` (hoặc null) → BLOCK + credit info

**AC:** (unit tests)
- `checkCreditLimit=null` → PASS, không gọi MDM
- Same currency, không vượt → PASS
- Same currency, vượt, WARNING → WARNING với đủ 4 số liệu
- Same currency, vượt, BLOCK → BLOCK với message
- Diff currency, MDM empty → BLOCK("Không tìm thấy tỷ giá...")
- `soTotalAfterTax = 100`, `exchangeRate = 23500` → `convertedValue = 2350000.00`
- CRM timeout → throw propagate lên caller

---

## TASK-3 — Wire vào createV2 + updateV2

**File:** `service/SoHeaderService.java` [MODIFY]

**Inject:** `CreditLimitCheckService creditLimitCheckService`

**Thêm vào `SoRequest`:**
```java
boolean confirmCreditOverLimit = false;
```

**Wire trong `createV2` — trước `validate(dto)`:**
```java
if (dto.getCustomerId() != null) {
    CreditCheckResult creditResult = creditLimitCheckService.check(
        context, dto.getCustomerId(),
        dto.getTotalAmountAfterTax(), dto.getCurrency()
    );
    if (creditResult.getStatus() == BLOCK) {
        throw new CreditLimitBlockException(creditResult);
    }
    if (creditResult.getStatus() == WARNING && !request.isConfirmCreditOverLimit()) {
        return SoResponse.creditWarning(creditResult);
    }
    // WARNING + confirmCreditOverLimit=true → tiếp tục bình thường
}
```

**Response mới:**
- `SoResponse.creditWarning(result)` → `code=SO_CREDIT_WARNING`, HTTP 200
- `CreditLimitBlockException` → `code=SO_CREDIT_BLOCK`, HTTP 422

**AC:**
- `customerId=null` → bỏ qua credit check, SO tạo bình thường
- PASS → SO tạo bình thường
- WARNING + `confirmCreditOverLimit=false` → HTTP 200 `SO_CREDIT_WARNING`, SO chưa save
- WARNING + `confirmCreditOverLimit=true` → SO tạo bình thường
- BLOCK → HTTP 422 `SO_CREDIT_BLOCK`, SO chưa save
- **updateV2: không check** (out-of-scope theo FRD)

---

## TASK-4 — MdmExchangeRateClient (Stub → Real)

**File:** `intergration/MdmExchangeRateClient.java` [NEW]

**Phase 1 — Stub** (deploy trước khi OD-002 confirmed):
```java
public Optional<BigDecimal> getExchangeRate(String fromCurrency, String toCurrency) {
    if (fromCurrency.equalsIgnoreCase(toCurrency)) return Optional.of(BigDecimal.ONE);
    return Optional.empty(); // stub: chưa có MDM API
}
```

**Phase 2 — Real** (sau khi OD-002 confirm):
- Thay stub bằng HTTP call đến MDM exchange rate endpoint
- Cache Redis `(from, to, ngày)` 30 phút

**AC:**
- Same currency → `Optional.of(1)`
- Khác currency (stub) → `Optional.empty()`

---

## TASK-5 — Audit Log `so_credit_check_log` (Phase 2 — Should)

**File:** `model/SoCreditCheckLog.java` [NEW]
**File:** `repository/SoCreditCheckLogRepo.java` [NEW]
**Migration:** thêm bảng `so_credit_check_log`

**Fields:**
```
soId, customerId, status (PASS/WARNING-CONFIRMED/WARNING-CANCELLED/BLOCK),
convertedValue, remainingCredit, overLimitAmount, creditLimitCurrency,
confirmedBy, confirmedAt, companyId
```

**AC:**
- Mỗi kết quả credit check đều có record trong bảng
- `status=WARNING-CONFIRMED` khi user bấm xác nhận
- `status=WARNING-CANCELLED` khi user bấm hủy (FE gọi cancel API)

---

## TASK-6 — Migration SQL + Config

**File:** `.agents/migration_so_fr013_credit_limit.sql` [NEW]

```sql
-- Thêm customerId vào so_header
ALTER TABLE scm_so_service.so_header
    ADD COLUMN IF NOT EXISTS customer_id BIGINT;
CREATE INDEX IF NOT EXISTS so_header_customer_id_idx
    ON scm_so_service.so_header (customer_id);

-- Phase 2: audit log
CREATE TABLE IF NOT EXISTS scm_so_service.so_credit_check_log (
    id               BIGINT        NOT NULL PRIMARY KEY,
    company_id       BIGINT        NOT NULL,
    so_id            BIGINT,
    customer_id      BIGINT        NOT NULL,
    status           VARCHAR(30)   NOT NULL,  -- PASS/WARNING-CONFIRMED/WARNING-CANCELLED/BLOCK
    converted_value  NUMERIC(30,4),
    remaining_credit NUMERIC(30,4),
    over_limit_amount NUMERIC(30,4),
    credit_limit_currency VARCHAR(10),
    block_reason     TEXT,
    confirmed_by     VARCHAR(50),
    confirmed_at     TIMESTAMPTZ,
    create_date      TIMESTAMPTZ   DEFAULT NOW()
);
```

---

## Checkpoint Matrix

| Checkpoint | Sau task | Kiểm tra |
|---|---|---|
| **CP-1** | TASK-1 | `curl` CRM API từ unit test: map đúng fields |
| **CP-2** | TASK-2 | Unit tests xanh hết (8 cases) |
| **CP-3** | TASK-3 | Integration test: WARNING flow (FE confirm + cancel) |
| **CP-4** | TASK-6 | Migration chạy thành công trên DEV |

---

## Open Decisions ảnh hưởng tới plan

| OD | Ảnh hưởng | Hành động |
|---|---|---|
| **OD-006** (fail-open/close khi CRM timeout) | TASK-3: khi catch exception → PASS hay BLOCK? | **Tạm fail-close**: exception → BLOCK. Confirm trước merge |
| **OD-002** (MDM Exchange Rate API) | TASK-4: thay stub bằng real | TASK-4 Phase 2 sau khi confirm |
| **customerId trên FE** | TASK-0: FE có gửi `customerId` không? | Xác nhận FE có trường này khi chọn KH |

---

## Effort ước tính

| Task | Effort | Phase |
|---|---|---|
| TASK-0 customerId field | 30 phút | 1 — Must |
| TASK-1 CrmCreditClient | 1.5h | 1 — Must |
| TASK-2 CreditLimitCheckService | 2h | 1 — Must |
| TASK-3 Wire vào createV2 | 1.5h | 1 — Must |
| TASK-4 MdmExchangeRateClient stub | 30 phút | 1 — Must |
| TASK-6 Migration + Config | 30 phút | 1 — Must |
| TASK-5 Audit Log | 1h | 2 — Should |
| **Tổng Phase 1** | **~6.5h** | |
