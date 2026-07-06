# TODO — FR-006 / TASK-005878: Loại mặt hàng trên Loại đơn bán hàng
**Date:** 2026-07-03 | **Branch:** `khoina` (MR !139) | **Base:** `plan-fr006.md`

---

## Trạng thái code (MR !139)

| Component | MR !139 | Vấn đề | Cần làm |
|---|---|---|---|
| `ISoTypeExtension` | ✅ | — | Verify |
| `SoTypeExtensionFactory` | ✅ | — | Verify |
| `CoreSoTypeExtension` | ✅ | — | Verify |
| `StavianSoTypeExtension` | ✅ | Thiếu `goodsPropertyId` | **Fix** |
| `StaSoTypeExt` entity | ✅ | Index thiếu `companyId` | **Fix** |
| `StaSoTypeExtRepo` | ✅ | Lookup thiếu `companyId` | **Fix** |
| `StaSoTypeExtService` | ✅ | Methods thiếu `companyId` | **Fix** |
| `SoTypeService` wire | ✅ | — | Verify |
| `TypeRequest.extData` | ✅ | — | Verify |
| `SoTransactionBusiness` validate | ✅ | Thiếu `goodsPropertyId` | **Fix** |
| Migration SQL | ❌ | Không có | **Tạo mới** |

---

## Phase A — Fix bugs trong MR !139

- [ ] **A-1** Tạo file `.agents/migration_so_stavian_fr006.sql`
  - Cột `so_type_code VARCHAR(100) NOT NULL`
  - Cột `company_id BIGINT NOT NULL`
  - Unique constraint: `(so_type_code, company_id)`
  - Index thêm trên `company_id`

- [ ] **A-2** Fix `StaSoTypeExt.java` — đổi unique index:
  ```java
  @Index(name = "sta_so_type_ext_uniq", columnList = "soTypeCode, companyId", unique = true)
  ```

- [ ] **A-3** Fix `StaSoTypeExtRepo.java` — đổi method:
  ```java
  Optional<StaSoTypeExt> findBySoTypeCodeAndCompanyId(String soTypeCode, Long companyId);
  ```

- [ ] **A-4** Fix `StaSoTypeExtService.java` — tất cả 3 methods nhận thêm `companyId`:
  - `upsert(context, soTypeCode, extData)` → dùng `context.getCompanyId()` khi lookup
  - `getAllowedCategories(soTypeCode, companyId)`
  - `findExtraFieldsAsMap(soTypeCode, companyId)`

- [ ] **A-5** Fix `StavianSoTypeExtension.java` — truyền `companyId` xuống service:
  - `afterSave`: dùng `ctx.getCompanyId()`
  - `loadExtraFields`: dùng `ctx.getCompanyId()`
  - `validateItemCategory`: dùng `ctx.getCompanyId()`

- [ ] **A-6** Fix `SoTransactionBusiness.java` — thêm `goodsPropertyId`:
  ```java
  List<Long> itemCategoryIds = Arrays.asList(
      itemDTO.getGoodsTypeId(),
      itemDTO.getGoodsOriginId(),
      itemDTO.getGoodsGroupId(),
      itemDTO.getGoodsPropertyId()   // ← THÊM
  );
  ```

- [ ] **A-7** Improve error message trong `StavianSoTypeExtension.validateItemCategory()`:
  ```java
  throw new BusinessException(
      "Item category không được phép trong loại đơn hàng '" + soTypeCode +
      "'. Category của item: " + itemIds + ". Danh mục hợp lệ: " + allowed
  );
  ```

---

## Phase B — Verify (không cần sửa, chỉ kiểm tra)

- [ ] **B-1** Verify `ISoTypeExtension` signature nhất quán với implementation
- [ ] **B-2** Verify `SoTypeExtensionFactory` được khởi tạo đúng tại `ApplicationReadyEvent`
- [ ] **B-3** Verify `TypeRequest` có field `Map<String, Object> extData`
- [ ] **B-4** Verify `SoTypeService.create/update/getById` hook đúng vào factory
- [ ] **B-5** Verify `CoreSoTypeExtension` tất cả methods là no-op (không throw)

---

## Phase C — Deploy & Seed

- [ ] **C-1** Chạy migration `migration_so_stavian_fr006.sql` trên DEV DB
  ```bash
  psql -h <host> -d nspace -U <user> -f .agents/migration_so_stavian_fr006.sql
  ```
  Verify: `SELECT table_name FROM information_schema.tables WHERE table_schema='scm_so_service' AND table_name='sta_so_type_ext';` → 1 row

- [ ] **C-2** Confirm `company_module_config` đã có row cho Stavian tenant (dùng chung từ FR-004)
  ```sql
  SELECT * FROM scm_so_service.company_module_config WHERE module_code = 'STAVIAN';
  ```

- [ ] **C-3** Deploy SO service branch `khoina` lên DEV
  - Verify startup log không lỗi `SoTypeExtensionFactory` hay `BeanCreation`

---

## Phase D — E2E Test (AC Matrix)

- [ ] **D-1 [AC-1]** POST `/so-type` (Stavian, `extData={itemCategoryIds:[100,200]}`) → 200 OK
  - Verify DB: `SELECT item_category_ids FROM scm_so_service.sta_so_type_ext WHERE so_type_code='<code>' AND company_id=<cid>;` → `[100,200]`

- [ ] **D-2 [AC-2]** GET `/so-type/{id}` (Stavian) → `response.extData.itemCategoryIds=[100,200]`

- [ ] **D-3 [AC-3]** PUT `/so-type/{id}` đổi `itemCategoryIds=[300]`
  - Verify DB: `SELECT COUNT(*) ... WHERE so_type_code=... AND company_id=...;` → **1** (upsert)

- [ ] **D-4 [AC-4]** Tạo SO dòng: item `goodsTypeId=999`, SoType giới hạn `[100,200]` → `4xx` + message có "category không được phép"

- [ ] **D-5 [AC-5]** Tạo SO dòng: SoType không có `itemCategoryIds` → 200 OK, không lỗi

- [ ] **D-6 [AC-6]** POST `/so-type` (Core tenant) không có extData → 200 OK, không row trong `sta_so_type_ext`

---

## Phase E — Code Review & Merge

- [ ] **E-1** Tác giả MR (!139) update branch với các fix từ Phase A
- [ ] **E-2** Re-request review — verify C-1, C-2, I-2 đã được address
- [ ] **E-3** Approve và merge `khoina` → `main`

---

## Blockers

| # | Blocker | Owner |
|---|---|---|
| B-1 | MDM `item-category` deploy DEV (cần cho AC-4 với data thật) | DevOps/MDM Team |
| B-2 | `company_module_config` Stavian đã seed chưa? | DevOps |
| B-3 | Xác nhận `soTypeCode` unique per-company (không phải global) | Tech Lead |
