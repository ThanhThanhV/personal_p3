# TODO — FR-013 / TASK-005888: Credit Limit Check khi Lưu SO

**Branch:** `khoina` | **Date:** 2026-07-06

---

## Phase 1 — Core (Must)

### TASK-0: Thêm `customerId` vào SoHeader (Blocker)
- [ ] Xác nhận FE đã gửi `customerId` (Long) khi tạo SO
- [ ] `SoHeader.java` — thêm `Long customerId`
- [ ] `SoHeaderDTO.java` — thêm `Long customerId`
- [ ] Migration SQL — `ALTER TABLE so_header ADD COLUMN customer_id BIGINT`
- [ ] Build pass: `./gradlew :service:build -x test`

### TASK-1: CrmCreditClient + CreditUsageDTO
- [ ] `dto/crm/CreditUsageDTO.java` — 5 fields (checkCreditLimit, remainingCredit, currencyCode, creditOverPolicy, accountId)
- [ ] `intergration/CrmCreditClient.java` — method `getCreditUsage(ctx, accountId)`
- [ ] `application-dev.yml` — thêm `nspace.service.crm.url` block
- [ ] Build pass

### TASK-2: CreditLimitCheckService
- [ ] `service/CreditLimitCheckService.java` — method `check(ctx, customerId, soTotalAfterTax, soCurrency)`
- [ ] `dto/response/CreditCheckResult.java` — PASS/WARNING/BLOCK + 4 fields số liệu
- [ ] Unit tests (8 cases):
  - [ ] checkCreditLimit=null → PASS
  - [ ] checkCreditLimit=false → PASS
  - [ ] same currency, không vượt → PASS
  - [ ] same currency, vượt, WARNING → WARNING + credit info
  - [ ] same currency, vượt, BLOCK → BLOCK
  - [ ] diff currency, MDM empty → BLOCK("Không tìm thấy tỷ giá...")
  - [ ] BigDecimal precision: 100 × 23500 = 2350000.00
  - [ ] CRM timeout → exception propagate
- [ ] Build + tests pass

### TASK-4: MdmExchangeRateClient (Stub)
- [ ] `intergration/MdmExchangeRateClient.java` — stub (same currency → 1, else empty)
- [ ] Build pass

### TASK-3: Wire vào createV2
- [ ] `dto/request/SoRequest.java` — thêm `boolean confirmCreditOverLimit`
- [ ] `SoHeaderService.java` — inject `CreditLimitCheckService`
- [ ] Wire trước `validate(dto)` trong `createV2`
- [ ] `exception/CreditLimitBlockException.java` [NEW]
- [ ] `dto/response/SoResponse.java` — thêm method `creditWarning(CreditCheckResult)`
- [ ] Exception handler → HTTP 422 cho `CreditLimitBlockException`
- [ ] Integration tests:
  - [ ] customerId=null → bỏ qua, SO save OK
  - [ ] PASS → SO save OK
  - [ ] WARNING + confirmCreditOverLimit=false → HTTP 200 SO_CREDIT_WARNING
  - [ ] WARNING + confirmCreditOverLimit=true → SO save OK
  - [ ] BLOCK → HTTP 422 SO_CREDIT_BLOCK
- [ ] Build + tests pass

### TASK-6: Migration SQL + Config
- [ ] `.agents/migration_so_fr013_credit_limit.sql` — `ADD COLUMN customer_id`
- [ ] Confirm config key `nspace.service.crm.url` match `@Value` trong `CrmCreditClient`
- [ ] Chạy migration SQL trên DEV
- [ ] Build final: `./gradlew :service:build`

---

## Checkpoint

- [ ] **CP-1**: CrmCreditClient test gọi được CRM DEV API
- [ ] **CP-2**: CreditLimitCheckService 8 unit tests xanh
- [ ] **CP-3**: Integration test WARNING flow (confirm + cancel)
- [ ] **CP-4**: Migration chạy OK trên DEV

---

## Confirm trước khi merge

- [ ] OD-006: CRM timeout → fail-close (BLOCK) đã được confirm
- [ ] FE gửi `customerId` trong SO payload
- [ ] DEV test E2E: KH có `checkCreditLimit=true`, tạo SO vượt hạn mức → popup WARNING

---

## Phase 2 — Audit Log (Should — sau Phase 1)

- [ ] TASK-5: `model/SoCreditCheckLog.java`
- [ ] TASK-5: `repository/SoCreditCheckLogRepo.java`
- [ ] TASK-5: Migration `so_credit_check_log` table
- [ ] TASK-5: Log sau mỗi credit check (PASS/WARNING-CONFIRMED/WARNING-CANCELLED/BLOCK)

---

## Blocker — chờ external

- [ ] **OD-002**: MDM Exchange Rate API (thay stub TASK-4 Phase 2)
- [ ] **OD-003**: Xác nhận CRM tính `remainingCredit` có exclude SO đang tạo không
