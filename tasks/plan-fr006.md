# Plan — FR-006 / TASK-005878: Loại mặt hàng trên Loại đơn bán hàng
**Service:** `scm-so-service` | **Branch gốc:** `khoina` (MR !139) | **Date:** 2026-07-03
**Spec:** `docs/ba-erp-scm-upgrade/SPEC-FR006-SO-TYPE-ITEM-CATEGORY.md`
**Trạng thái:** MR !139 đã có skeleton — cần fix 2 critical bugs trước khi merge.

---

## Dependency Graph

```
TASK-0   Migration SQL (sta_so_type_ext) ← phải chạy trước mọi thứ
   │
TASK-1   StaSoTypeExt entity + Repo + DTO + Service (stavian module)
   │
TASK-2   ISoTypeExtension interface + Factory + Core impl (service module)
   │
TASK-3   StavianSoTypeExtension (service module, dùng TASK-1)
   │
TASK-4   Wire SoTypeService: extData trong TypeRequest/TypeResponse + afterSave/load
   │
TASK-5   Wire validateItemCategory vào SoTransactionBusiness (mục 2.7)
   │
TASK-6   Verify AC-1 → AC-6 (E2E test trên DEV)
```

> **TASK-005878 chịu trách nhiệm TASK-0 → TASK-5.**
> **Validate dòng SO (TASK-5) là scope FR-006 phần 2.7 — không phải TASK-006082.**
> TASK-006082 sẽ *gọi* `validateItemCategory()` đã có sẵn.

---

## Phân tích MR !139 — Trạng thái hiện tại

| Hạng mục | MR !139 đã làm | Vấn đề cần fix |
|---|---|---|
| ISoTypeExtension interface | ✅ Có | Signature đã đổi sang `String code` — OK |
| SoTypeExtensionFactory | ✅ Có | — |
| CoreSoTypeExtension | ✅ Có | — |
| StavianSoTypeExtension | ✅ Có | Thiếu `goodsPropertyId` (C-1) |
| StaSoTypeExt entity | ✅ Có | Đổi sang `soTypeCode String` — cần fix multi-tenant (I-2) |
| StaSoTypeExtRepo | ✅ Có | Cần thêm `companyId` filter (I-2) |
| StaSoTypeExtService | ✅ Có | Cần fix lookup theo `companyId` |
| SoTypeService wire | ✅ Có | Dùng `code` — OK |
| SoTransactionBusiness validate | ✅ Có | Thiếu `goodsPropertyId` (C-1) |
| Migration SQL | ❌ **Không có** | Phải tạo mới cho `soTypeCode` (C-2) |
| TypeRequest.extData | ✅ Có (MR) | — |

**Kết luận:** MR !139 gần xong, cần fix 3 điểm trước khi merge.

---

## TASK-0 — Migration SQL

**File:** `.agents/migration_so_stavian_fr006.sql`

**Nội dung cần tạo** (dùng `soTypeCode` thay `soTypeId` theo quyết định MR):

```sql
CREATE TABLE IF NOT EXISTS scm_so_service.sta_so_type_ext (
    id                BIGINT PRIMARY KEY,
    so_type_code      VARCHAR(100) NOT NULL,
    company_id        BIGINT NOT NULL,
    item_category_ids JSONB,
    status            INT DEFAULT 1,
    create_by         VARCHAR(50),
    update_by         VARCHAR(50),
    create_date       TIMESTAMPTZ,
    modified_date     TIMESTAMPTZ,
    CONSTRAINT sta_so_type_ext_uniq UNIQUE (so_type_code, company_id)
);
CREATE INDEX IF NOT EXISTS sta_so_type_ext_company_idx
    ON scm_so_service.sta_so_type_ext (company_id);
```

> ⚠️ MR !139 tạo unique index chỉ trên `soTypeCode` — **phải đổi thành `(soTypeCode, companyId)`** để tránh cross-tenant conflict.

**AC:** `SELECT table_name FROM information_schema.tables WHERE table_schema='scm_so_service' AND table_name='sta_so_type_ext'` → 1 row

---

## TASK-1 — Entity + Repo + DTO + Service (stavian module)

**Files:**
- `stavian/.../model/StaSoTypeExt.java` — thêm `companyId` vào unique index: `columnList = "soTypeCode, companyId"`
- `stavian/.../repository/StaSoTypeExtRepo.java` — đổi thành `findBySoTypeCodeAndCompanyId(String, Long)`
- `stavian/.../dto/StaSoTypeExtData.java` — giữ nguyên
- `stavian/.../service/StaSoTypeExtService.java` — tất cả method nhận thêm `companyId`:
  - `upsert(context, soTypeCode, extData)` → lookup bằng `(code, companyId)`
  - `getAllowedCategories(soTypeCode, companyId)`
  - `findExtraFieldsAsMap(soTypeCode, companyId)`

**Thay đổi so với MR !139:**
```java
// Trước (MR)
Optional<StaSoTypeExt> findBySoTypeCode(String soTypeCode);

// Sau (fix)
Optional<StaSoTypeExt> findBySoTypeCodeAndCompanyId(String soTypeCode, Long companyId);
```

**AC:** Unit test upsert 2 company khác nhau cùng code `"SO-01"` → 2 rows tách biệt, không conflict

---

## TASK-2 — ISoTypeExtension + Factory + CoreSoTypeExtension

**Không thay đổi so với MR !139** — signature đã đúng:
```java
void validateItemCategory(RequestContext ctx, String soTypeCode, Collection<Long> categoryIds);
```

**Kiểm tra Factory:** đảm bảo `byCode` map được populate đúng tại `ApplicationReadyEvent`.

**AC:** Log startup không có `NullPointerException` từ `SoTypeExtensionFactory`

---

## TASK-3 — StavianSoTypeExtension (fix C-1 + cập nhật companyId)

**File:** `service/.../provider/stavian/StavianSoTypeExtension.java`

**Fix 1 — thêm `goodsPropertyId` (C-1):**
```java
// SoTransactionBusiness.java — thay Arrays.asList 3 items thành 4:
List<Long> itemCategoryIds = Arrays.asList(
    itemDTO.getGoodsTypeId(),
    itemDTO.getGoodsOriginId(),
    itemDTO.getGoodsGroupId(),
    itemDTO.getGoodsPropertyId()   // ← THÊM
);
```

**Fix 2 — truyền companyId vào service calls:**
```java
@Override
public void afterSave(RequestContext ctx, String soTypeCode, Map<String, Object> extData) {
    staSoTypeExtService.upsert(ctx, soTypeCode, extData);  // companyId từ ctx
}

@Override
public List<Long> getAllowedCategories(RequestContext ctx, String soTypeCode) {
    return staSoTypeExtService.getAllowedCategories(soTypeCode, ctx.getCompanyId());
}
```

> Note: `validateItemCategory` nhận `RequestContext` nên có đủ `companyId` để truyền xuống service.

**Fix 3 — cải thiện error message (S-1):**
```java
throw new BusinessException(
    "Item category không được phép trong loại đơn hàng '" + soTypeCode +
    "'. Category của item: " + itemIds + ". Danh mục hợp lệ: " + allowed
);
```

**AC:** AC-4 — item thuộc category 999, SoType giới hạn [100, 200] → lỗi đúng message

---

## TASK-4 — Wire SoTypeService

**File:** `service/.../service/SoTypeService.java`

MR !139 đã wire đúng (dùng `soType.getCode()`). Chỉ cần verify `TypeRequest` có `extData`:

```java
// TypeRequest.java — thêm field (nếu MR đã làm rồi thì skip)
private Map<String, Object> extData;
```

**Verify `getById` trả extData:**
```java
Map<String, Object> extra = soTypeExtFactory.get(context.getCompanyId())
        .loadExtraFields(context, soType.getCode());
TypeResponse response = TypeResponse.of(soType, extra);
```

**AC:** AC-1, AC-2, AC-3 — CRUD SoType Stavian với extData

---

## TASK-5 — Wire validateItemCategory vào SoTransactionBusiness (mục 2.7)

**File:** `service/.../handler/transaction/so/SoTransactionBusiness.java`

Inject `SoTypeExtensionFactory` và gọi sau khi lấy `itemDTO`:

```java
@Autowired
private SoTypeExtensionFactory soTypeExtFactory;

// Trong processRecord(), sau record.setItemName(...):
String soTypeCode = prHeaderDTO.getType();   // SO type code từ header
List<Long> itemCategoryIds = Arrays.asList(
    itemDTO.getGoodsTypeId(),
    itemDTO.getGoodsOriginId(),
    itemDTO.getGoodsGroupId(),
    itemDTO.getGoodsPropertyId()
);
soTypeExtFactory.get(context.getCompanyId())
    .validateItemCategory(context, soTypeCode, itemCategoryIds);
```

> **Lưu ý:** `prHeaderDTO.getType()` trả về SO type **code** (String) — đã xác nhận từ `SoHeaderDTO`.
> `ItemDTO` dùng từ `scm-inv-service SDK` — đã xác nhận có đủ 4 fields category.

**AC:** AC-4 (lỗi đúng), AC-5 (pass khi không cấu hình), AC-6 (Core no-op)

---

## TASK-6 — Verify E2E (AC Matrix)

| AC | Test | Expected |
|---|---|---|
| AC-1 | POST /so-type (Stavian) `extData={itemCategoryIds:[100,200]}` | DB: `sta_so_type_ext` có row |
| AC-2 | GET /so-type/{id} (Stavian) | `response.extData.itemCategoryIds=[100,200]` |
| AC-3 | PUT /so-type/{id} đổi `itemCategoryIds=[300]` | `sta_so_type_ext` upsert — không tạo row mới |
| AC-4 | Tạo SO dòng: item `goodsTypeId=999`, SoType giới hạn `[100,200]` | `4xx` + message đúng |
| AC-5 | Tạo SO dòng: SoType không có `itemCategoryIds` | Pass, không lỗi |
| AC-6 | POST /so-type (Core tenant) | Tạo thành công, `CoreSoTypeExtension` no-op |

**DB verify AC-1:**
```sql
SELECT * FROM scm_so_service.sta_so_type_ext
WHERE so_type_code = 'SO-01' AND company_id = <stavian_cid>;
-- Phải có 1 row
```

**DB verify AC-3 (upsert):**
```sql
SELECT COUNT(*) FROM scm_so_service.sta_so_type_ext
WHERE so_type_code = 'SO-01' AND company_id = <stavian_cid>;
-- Phải = 1 (không tạo row mới)
```

---

## Checklist tổng

| # | Task | Owner | Status |
|---|---|---|---|
| 0 | Migration SQL (soTypeCode + companyId unique constraint) | Dev | ⬜ |
| 1 | Fix entity index + repo + service (thêm companyId) | Dev | ⬜ |
| 2 | ISoTypeExtension + Factory + Core — verify, không sửa | Dev | ⬜ |
| 3 | StavianSoTypeExtension fix: goodsPropertyId + companyId | Dev | ⬜ |
| 4 | SoTypeService wire — verify TypeRequest có extData | Dev | ⬜ |
| 5 | SoTransactionBusiness: inject factory + gọi validate | Dev | ⬜ |
| 6 | E2E test AC-1 → AC-6 | Dev/QA | ⬜ |

---

## Blockers / Open Questions

| # | Câu hỏi | Impact |
|---|---|---|
| B-1 | `SoHeaderDTO.getType()` có trả về SO type code đúng không trong mọi luồng tạo SO? | TASK-5 |
| B-2 | MDM `item-category` đã deploy DEV chưa? | AC-4 test thực tế |
| B-3 | `CompanyModuleConfig` cho Stavian tenant đã seed chưa? | Factory cần có row |
