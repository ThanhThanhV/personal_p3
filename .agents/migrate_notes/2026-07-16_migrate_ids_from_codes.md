# Migration Note: Switch from Code fields to ID fields (Long)

Date: 2026-07-16
Version: 1.0.0-IDs

## 1. Context & Motivation
Following the business requirements, transaction records (SO transactions and DO transactions) should not store descriptive code attributes (`itemCode`, `siteCode`, `warehouseCode`) directly in the database. Instead, they must hold their respective MDM / Database identifiers (`itemId`, `siteId`, `warehouseId`, `lotId`, `locationId` as `Long` values).
However:
- The DTOs returned to the Front-End (FE) must still include both IDs and Codes/Names.
- When creating or searching, if the FE sends Codes, they must be resolved to IDs with higher priority. If Codes are absent but IDs are provided, the IDs are used.

---

## 2. DB Schema Changes (PostgreSQL DDL)
The migration file `2026-07-16_migrate_ids_from_codes.sql` has been created.
- **Added Columns**: `item_id`, `site_id`, `warehouse_id`, `lot_id`, `location_id` (`BIGINT`) on both `so_transaction` and `do_transaction`.
- **Removed Columns**: `item_code`, `site_code`, `warehouse_code` on both `so_transaction` and `do_transaction`.
- **Indexes**: Replaced indexes on `item_code`, `site_code`, `warehouse_code` with new indexes targeting the ID fields.

---

## 3. Application Changes
1. **Entity Classes**: Updated `SoTransaction` and `DoTransaction` fields. Changed JPA mapping and indices.
2. **DTO Classes**: Updated `SoTransactionDTO` and `DoTransactionDTO` in both the SDK and Service modules. Reordered properties to group `id`, `code`, `name` sequentially.
3. **Repository Classes**: Corrected constructor projections `NEW SoTransactionDTO(...)` and `NEW DoTransactionDTO(...)` in JPQL queries to select `itemId`/`siteId`/`warehouseId` rather than code columns.
4. **Custom Batch Repositories**: Modified batch insert/update pure SQL strings in `SoTransactionCustomRepo` and `DoTransactionCustomRepo` to bind IDs to `item_id`, `site_id`, `warehouse_id`, `lot_id`, `location_id`.
5. **Lookup & Resolution Logic (via `EntityReferenceResolver`)**:
   - Created the interface [IItemSiteWarehouseDTO](file:///D:/SOURCE_CODE/sicix-v3/erp/scm/scm-so-service/sdk/src/main/java/com/xdp/scm_so/sdk/dto/IItemSiteWarehouseDTO.java) implemented by both SDK and Service DTOs.
   - Introduced [EntityReferenceResolver](file:///D:/SOURCE_CODE/sicix-v3/erp/scm/scm-so-service/service/src/main/java/com/xdp/so/service/support/EntityReferenceResolver.java) to encapsulate all lookups (Code -> ID) and back-fills (ID -> Code/Name).
   - Replaced custom logic inside [BaseTransactionHandler](file:///D:/SOURCE_CODE/sicix-v3/erp/scm/scm-so-service/service/src/main/java/com/xdp/so/handler/transaction/BaseTransactionHandler.java) with calls to this resolver.
   - Updated [SoTransactionService](file:///D:/SOURCE_CODE/sicix-v3/erp/scm/scm-so-service/service/src/main/java/com/xdp/so/service/SoTransactionService.java) and [DoTransactionService](file:///D:/SOURCE_CODE/sicix-v3/erp/scm/scm-so-service/service/src/main/java/com/xdp/so/service/DoTransactionService.java) to delegate search-parameter resolution and DTO enrichment to `EntityReferenceResolver`.
6. **Thread-Safety Improvements**: Removed `parallelStream()` from `BaseTransactionHandler` and `DoTransactionHandler` to prevent high CPU usage and thread-safety race condition bugs on PROD.
