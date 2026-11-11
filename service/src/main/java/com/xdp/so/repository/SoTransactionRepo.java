package com.xdp.so.repository;

import com.xdp.lib.repo.BaseRepo;
import com.xdp.so.dto.SoTransactionDTO;
import com.xdp.so.dto.projection.SoTransactionProjection;
import com.xdp.so.dto.response.SalesByCustomerReportRow;
import com.xdp.so.dto.response.SalesBySalespersonReportRow;
import com.xdp.so.dto.response.SoExecutionReportRow;
import com.xdp.so.model.SoTransaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

@Repository
public interface SoTransactionRepo extends BaseRepo<SoTransaction, Long> {

    /**
     * Nhu cầu MRP: dòng SO (status <> 0) của SO đã duyệt, chưa đóng (orderStatus <> 'close').
     * allItems / allSites = TRUE thì bỏ qua itemIds / siteIds (truyền tập giả để IN không rỗng).
     */
    @Query("""
            SELECT NEW com.xdp.so.dto.projection.SoOpenLine(
                sot.id, soh.id, soh.code, sot.itemId, sot.itemName, sot.siteId, sot.warehouseId, sot.unit, sot.quantity,
                sot.firstDeliveryDate, sot.lastDeliveryDate, soh.shippingDate, soh.documentDate
            )
            FROM SoTransaction sot
            JOIN SoHeader soh ON soh.companyId = sot.companyId AND soh.id = sot.headerId
            WHERE sot.companyId = :cid
              AND soh.status = :approvedStatus
              AND (soh.orderStatus IS NULL OR soh.orderStatus <> 'close')
              AND sot.status <> 0
              AND (:allItems = TRUE OR sot.itemId IN :itemIds)
              AND (:allSites = TRUE OR sot.siteId IN :siteIds)
            """)
    List<com.xdp.so.dto.projection.SoOpenLine> findOpenDemandLines(
            @Param("cid") Long cid,
            @Param("approvedStatus") Integer approvedStatus,
            @Param("allItems") boolean allItems,
            @Param("itemIds") Set<Long> itemIds,
            @Param("allSites") boolean allSites,
            @Param("siteIds") Set<Long> siteIds
    );

    @Query("""
            SELECT NEW com.xdp.so.dto.SoTransactionDTO(
                sot.id, sot.code, soh.id, soh.code, sot.itemId, sot.itemName, sot.siteId, sot.warehouseId,
                sot.unit, sot.taxCode, sot.taxRate, sot.quantity, sot.unitCost, sot.priceRuleId, sot.originalPrice, sot.sellingPrice,
                sot.discountRuleId, sot.discountValue, sot.discountAmount, sot.discountPrice,
                sot.totalAmountBeforeTax, sot.totalAmountAfterTax, sot.description, sot.data,
                sot.companyId, sot.createDate, sot.createBy, sot.modifiedDate, sot.updateBy, sot.version, sot.status
            )
            FROM SoTransaction sot
            JOIN SoHeader soh ON sot.headerId = soh.id
            WHERE sot.companyId = :cid
              AND (sot.headerId = :headerId)
              AND (:siteId IS NULL OR sot.siteId = :siteId)
              AND (:warehouseId IS NULL OR sot.warehouseId = :warehouseId)
              AND (:status = -1 OR sot.status = :status)
            """)
    Page<SoTransactionDTO> search(
            @Param("cid") Long cid,
            @Param("headerId") Long headerId,
            @Param("siteId") Long siteId,
            @Param("warehouseId") Long warehouseId,
            @Param("status") Integer status,
            Pageable pageable
    );

    @Query(
            value = """
                    WITH 
                    /* === 1) Lấy danh sách SO liên quan === */
                    base_so AS (
                        SELECT id
                        FROM {h-schema}so_transaction sot
                        WHERE sot.company_id = :cid
                          AND sot.header_id = :headerId
                          AND (:itemId IS NULL OR sot.item_id = :itemId)
                          AND (:siteId IS NULL OR sot.site_id = :siteId)
                          AND (:warehouseId IS NULL OR sot.warehouse_id = :warehouseId)
                          AND (:status = -1 OR sot.status = :status)
                    ),
                    
                    /* === 2) Tổng quantity của SO === */
                    po_total AS (
                        SELECT 
                            sot.id AS ref_id,
                            SUM(sot.quantity) AS total_quantity
                        FROM {h-schema}so_transaction sot
                        WHERE sot.id IN (SELECT id FROM base_so)
                        GROUP BY sot.id
                    ),
                    
                    /* === 3) Tổng draft DO status=5 theo ref SO === */
                    draft_total AS (
                        SELECT 
                            dot.ref_id AS ref_id,
                            SUM(dot.quantity) AS total_draft
                        FROM {h-schema}do_transaction dot
                        JOIN {h-schema}do_header doh 
                            ON doh.id = dot.header_id
                        WHERE doh.status = 5
                          AND dot.ref_id IN (SELECT id FROM base_so)
                        GROUP BY dot.ref_id
                    ),
                    
                    /* === 4) Draft thuộc GR khác === */
                    draft_other AS (
                        SELECT 
                            dot.ref_id AS ref_id,
                            SUM(dot.quantity) AS other_draft
                        FROM {h-schema}do_transaction dot
                        JOIN {h-schema}do_header doh 
                            ON doh.id = dot.header_id
                        WHERE doh.status = 5
                          AND dot.ref_id IN (SELECT id FROM base_so)
                          AND dot.header_id <> :headerId
                        GROUP BY dot.ref_id
                    ),
                    
                    /* === 5) Tổng usage SO → DO === */
                    used_total AS (
                        SELECT 
                            ru.source_trans_id AS ref_id,
                            SUM(ru.quantity) AS total_used
                        FROM {h-schema}ref_usage ru
                        WHERE ru.source_type = 'SO'
                          AND ru.target_type = 'DO'
                          AND ru.source_trans_id IN (SELECT id FROM base_so)
                        GROUP BY ru.source_trans_id
                    ),
                    
                    /* === 6) Usage thuộc DO khác === */
                    used_other AS (
                        SELECT 
                            ru.source_trans_id AS ref_id,
                            SUM(ru.quantity) AS other_used
                        FROM {h-schema}ref_usage ru
                        WHERE ru.source_type = 'SO'
                          AND ru.target_type = 'DO'
                          AND ru.source_trans_id IN (SELECT id FROM base_so)
                          AND ru.target_trans_id NOT IN (
                              SELECT id FROM {h-schema}do_transaction
                              WHERE header_id = :headerId
                          )
                        GROUP BY ru.source_trans_id
                    )
                    
                    SELECT 
                        sot.id AS id,
                        sot.code AS code,
                        sot.header_id AS headerId,
                        sot.header_code AS headerCode,
                    
                        sot.item_id AS itemId,
                        sot.item_name AS itemName,
                    
                        sot.site_id AS siteId,
                        sot.warehouse_id AS warehouseId,
                        sot.location_id AS locationId,
                        sot.lot_id AS lotId,
                    
                        sot.unit AS unit,
                        sot.tax_code AS taxCode,
                        sot.tax_rate AS taxRate,
                        sot.quantity AS quantity,
                        sot.unit_cost AS unitCost,
                    
                        sot.price_rule_id AS priceRuleId,
                        sot.selling_price AS sellingPrice,
                        sot.discount_rule_id AS discountRuleId,
                        sot.discount_value AS discountValue,
                        sot.discount_amount AS discountAmount,
                        sot.discount_price AS discountPrice,
                        sot.total_amount_before_tax AS totalAmountBeforeTax,
                        sot.total_amount_after_tax AS totalAmountAfterTax,
                    
                        sot.description AS description,
                    
                        sot.company_id AS companyId,
                        sot.create_date AS createDate,
                        sot.create_by AS createBy,
                        sot.modified_date AS modifiedDate,
                        sot.update_by AS updateBy,
                        sot.version AS version,
                        sot.status AS status,
                        soh.is_keep_stock AS isKeepStock,
                    
                        /* Remaining Info */
                        COALESCE(p_t.total_quantity, 0) AS totalQuantity,
                        COALESCE(d_t.total_draft, 0) AS draftQuantity,
                        COALESCE(u_t.total_used, 0) AS usedQuantity,
                    
                        GREATEST(COALESCE(d_o.other_draft, 0), 0) AS otherDraftQuantity,
                        GREATEST(COALESCE(u_o.other_used, 0), 0) AS otherUsedQuantity,
                    
                        /* remaining = SO - (totalDraft + totalUsed) */
                        COALESCE(p_t.total_quantity, 0)
                        - COALESCE(d_t.total_draft, 0)
                        - COALESCE(u_t.total_used, 0)
                            AS remainingQuantity
                    
                    FROM {h-schema}so_transaction sot
                    LEFT JOIN {h-schema}so_header soh ON soh.id = sot.header_id AND soh.company_id = sot.company_id
                    LEFT JOIN po_total p_t ON p_t.ref_id = sot.id
                    LEFT JOIN draft_total d_t ON d_t.ref_id = sot.id
                    LEFT JOIN draft_other d_o ON d_o.ref_id = sot.id
                    LEFT JOIN used_total u_t ON u_t.ref_id = sot.id
                    LEFT JOIN used_other u_o ON u_o.ref_id = sot.id
                    
                    WHERE sot.company_id = :cid
                      AND sot.header_id = :headerId
                      AND (:itemId IS NULL OR sot.item_id = :itemId)
                      AND (:siteId IS NULL OR sot.site_id = :siteId)
                      AND (:warehouseId IS NULL OR sot.warehouse_id = :warehouseId)
                      AND (:status = -1 OR sot.status = :status)
                      AND (
                            :remainingStock = FALSE OR
                            (COALESCE(p_t.total_quantity, 0)
                            - COALESCE(d_t.total_draft, 0)
                            - COALESCE(u_t.total_used, 0)) > 0
                      )
                    ORDER BY sot.id
                    """,
            countQuery = """
                    SELECT COUNT(*)
                    FROM {h-schema}so_transaction sot
                    WHERE sot.company_id = :cid
                      AND sot.header_id = :headerId
                      AND (:itemId IS NULL OR sot.item_id = :itemId)
                      AND (:siteId IS NULL OR sot.site_id = :siteId)
                      AND (:warehouseId IS NULL OR sot.warehouse_id = :warehouseId)
                      AND (:status = -1 OR sot.status = :status)
                    """,
            nativeQuery = true
    )
    Page<SoTransactionProjection> searchForDO(
            @Param("cid") Long cid,
            @Param("headerId") Long headerId,
            @Param("itemId") Long itemId,
            @Param("siteId") Long siteId,
            @Param("warehouseId") Long warehouseId,
            @Param("remainingStock") boolean remainingStock,
            @Param("status") Integer status,
            Pageable pageable
    );

    @Query("""
            SELECT NEW com.xdp.so.dto.SoTransactionDTO(
                sot.id, sot.code, soh.id, soh.code, sot.itemId, sot.itemName, sot.siteId, sot.warehouseId,
                sot.unit, sot.taxCode, sot.taxRate, sot.quantity, sot.unitCost, sot.priceRuleId, sot.originalPrice, sot.sellingPrice,
                sot.discountRuleId, sot.discountValue, sot.discountAmount, sot.discountPrice,
                sot.totalAmountBeforeTax, sot.totalAmountAfterTax, sot.description, sot.data,
                sot.companyId, sot.createDate, sot.createBy, sot.modifiedDate, sot.updateBy, sot.version, sot.status
            )
            FROM SoTransaction sot
            JOIN SoHeader soh ON sot.headerId = soh.id
            WHERE sot.companyId = :cid
              AND (-1L = :status OR soh.status = :status)
              AND (
                LOWER(CONCAT(COALESCE(soh.code, ''), COALESCE(soh.name, ''), COALESCE(sot.itemName, '')))
                LIKE CONCAT('%', LOWER(:keyword), '%')
                OR :keyword = '#'
              )
              AND (:itemId IS NULL OR sot.itemId = :itemId)
            """)
    Page<SoTransactionDTO> searchBy(
            @Param("cid") Long cid,
            @Param("keyword") String keyword,
            @Param("itemId") Long itemId,
            @Param("status") Integer status,
            Pageable pageable
    );

    @Query("""
            SELECT NEW com.xdp.so.dto.SoTransactionDTO(
                sot.id, sot.code, soh.id, soh.code, sot.itemId, sot.itemName, sot.siteId, sot.warehouseId,
                sot.unit, sot.taxCode, sot.taxRate, sot.quantity, sot.unitCost, sot.priceRuleId, sot.originalPrice, sot.sellingPrice,
                sot.discountRuleId, sot.discountValue, sot.discountAmount, sot.discountPrice,
                sot.totalAmountBeforeTax, sot.totalAmountAfterTax, sot.description, sot.data,
                sot.companyId, sot.createDate, sot.createBy, sot.modifiedDate, sot.updateBy, sot.version, sot.status
            )
            FROM SoTransaction sot
            JOIN SoHeader soh ON sot.headerId = soh.id
            WHERE sot.companyId = :cid
              AND (sot.id IN (:ids))
            """)
    Stream<SoTransactionDTO> getByIds(@Param("cid") Long cid, @Param("ids") Set<Long> ids);

    @Query("""
            SELECT NEW com.xdp.so.dto.SoTransactionDTO(
                sot.id, sot.code, soh.id, soh.code, sot.itemId, sot.itemName, sot.siteId, sot.warehouseId,
                sot.unit, sot.taxCode, sot.taxRate, sot.quantity, sot.unitCost, sot.priceRuleId, sot.originalPrice, sot.sellingPrice,
                sot.discountRuleId, sot.discountValue, sot.discountAmount, sot.discountPrice,
                sot.totalAmountBeforeTax, sot.totalAmountAfterTax, sot.description, sot.data,
                sot.companyId, sot.createDate, sot.createBy, sot.modifiedDate, sot.updateBy, sot.version, sot.status
            )
            FROM SoTransaction sot
            JOIN SoHeader soh ON sot.headerId = soh.id
            WHERE sot.companyId = :cid
              AND (sot.headerId IN (:headerIds))
            """)
    Stream<SoTransactionDTO> getByHeaderIds(@Param("cid") Long cid, @Param("headerIds") Set<Long> headerIds);

    @Query("""
            SELECT DISTINCT NEW com.xdp.so.dto.SoTransactionDTO(
                sot.id, sot.code, soh.id, soh.code, sot.itemId, sot.itemName, sot.siteId, sot.warehouseId,
                sot.unit, sot.taxCode, sot.taxRate, sot.quantity, sot.unitCost, sot.priceRuleId, sot.originalPrice, sot.sellingPrice,
                sot.discountRuleId, sot.discountValue, sot.discountAmount, sot.discountPrice,
                sot.totalAmountBeforeTax, sot.totalAmountAfterTax, sot.description, sot.data,
                sot.companyId, sot.createDate, sot.createBy, sot.modifiedDate, sot.updateBy, sot.version, sot.status
            )
            FROM SoTransaction sot
            JOIN SoHeader soh ON sot.headerId = soh.id
            WHERE sot.companyId = :cid
              AND ('#' IN :customerCodes OR soh.customerCode IN :customerCodes)
              AND ('#' IN :soHeaderCodes OR soh.code IN :soHeaderCodes)
              AND (soh.shippingDate >= COALESCE(:fromShippingDate, soh.shippingDate))
              AND (soh.shippingDate <= COALESCE(:toShippingDate, soh.shippingDate))
              AND (-1 = :status OR soh.status = :status)
            """)
    Stream<SoTransactionDTO> getListBy(
            @Param("cid") Long cid,
            @Param("customerCodes") Set<String> customerCodes,
            @Param("soHeaderCodes") Set<String> soHeaderCodes,
            @Param("fromShippingDate") Instant fromShippingDate,
            @Param("toShippingDate") Instant toShippingDate,
            @Param("status") Integer status
    );

    @Query("""
            SELECT NEW com.xdp.so.dto.SoTransactionDTO(
                sot.id, sot.code, soh.id, soh.code,
                sot.itemId, sot.itemName,
                sot.siteId, sot.warehouseId, sot.unit,
                sot.quantity, sot.data, sot.status
            )
            FROM SoTransaction sot
            JOIN SoHeader soh ON sot.headerId = soh.id
            WHERE sot.companyId = :cid
              AND EXISTS (
                  SELECT 1
                  FROM DoTransaction dot
                  INNER JOIN DoHeader doh ON doh.id = dot.headerId
                  WHERE dot.companyId = :cid
                    AND dot.refCode = sot.code
                    AND (-1 = :status OR doh.status = :status)
              )
              AND ('#' IN :customerCodes OR soh.customerCode IN :customerCodes)
              AND ('#' IN :soHeaderCodes OR soh.code IN :soHeaderCodes)
              AND (soh.shippingDate >= COALESCE(:fromShippingDate, soh.shippingDate))
              AND (soh.shippingDate <= COALESCE(:toShippingDate, soh.shippingDate))
              AND (-1 = :status OR soh.status = :status)
            """)
    Stream<SoTransactionDTO> getListForProd(
            @Param("cid") Long cid,
            @Param("customerCodes") Set<String> customerCodes,
            @Param("soHeaderCodes") Set<String> soHeaderCodes,
            @Param("fromShippingDate") Instant fromShippingDate,
            @Param("toShippingDate") Instant toShippingDate,
            @Param("status") Integer status
    );

    /**
     * tìm dòng SO theo item, chỉ SO header đã duyệt, kèm remainingQuantity để scm-po-service gắn "Đơn bán hàng"
     * vào 1 dòng PO. Khác {@link #searchForDO}: KHÔNG có khái niệm "nháp" (draft_total/draft_other)
     * vì đó là khái niệm riêng của luồng Giao hàng (do_transaction/do_header), không áp dụng cho PO —
     * remainingQuantity ở đây chỉ trừ đi phần đã dùng qua ref_usage (target_type='PO').
     * Tìm CROSS toàn bộ SO header (không giới hạn theo 1 headerId) — khác searchForDO vốn chỉ tìm
     * trong 1 SO header cụ thể.
     * KHÔNG phân trang (đây là truy vấn "lấy toàn bộ candidate cho dropdown popup", không phải
     * danh sách UI cần phân trang) — trả thẳng List, theo đúng pattern {@link #getListForProd}/
     * {@link #getSoTransactionDTOsBy}, không dùng size=9999 giả lấy-hết qua Pageable.
     */
    @Query(
            value = """
                    WITH
                    /* === 1) SO line thuộc header đã duyệt, đúng item === */
                    base_so AS (
                        SELECT sot.id
                        FROM {h-schema}so_transaction sot
                        JOIN {h-schema}so_header soh ON soh.id = sot.header_id AND soh.company_id = sot.company_id
                        WHERE sot.company_id = :cid
                          AND soh.status = :approvedStatus
                          AND (:itemId IS NULL OR sot.item_id = :itemId)
                          AND (:status = -1 OR sot.status = :status)
                    ),

                    /* === 2) Tổng SL đã bị PO khác phân bổ (ref_usage: SO -> PO) === */
                    used_total AS (
                        SELECT
                            ru.source_trans_id AS ref_id,
                            SUM(ru.quantity) AS total_used
                        FROM {h-schema}ref_usage ru
                        WHERE ru.source_type = 'SO'
                          AND ru.target_type = 'PO'
                          AND ru.source_trans_id IN (SELECT id FROM base_so)
                        GROUP BY ru.source_trans_id
                    )

                    SELECT
                        sot.id AS id,
                        sot.code AS code,
                        sot.header_id AS headerId,
                        sot.header_code AS headerCode,

                        sot.item_id AS itemId,
                        sot.item_name AS itemName,

                        sot.site_id AS siteId,
                        sot.warehouse_id AS warehouseId,
                        sot.location_id AS locationId,
                        sot.lot_id AS lotId,

                        sot.unit AS unit,
                        sot.tax_code AS taxCode,
                        sot.tax_rate AS taxRate,
                        sot.quantity AS quantity,
                        sot.unit_cost AS unitCost,

                        sot.price_rule_id AS priceRuleId,
                        sot.selling_price AS sellingPrice,
                        sot.discount_rule_id AS discountRuleId,
                        sot.discount_value AS discountValue,
                        sot.discount_amount AS discountAmount,
                        sot.discount_price AS discountPrice,
                        sot.total_amount_before_tax AS totalAmountBeforeTax,
                        sot.total_amount_after_tax AS totalAmountAfterTax,

                        sot.description AS description,

                        sot.company_id AS companyId,
                        sot.create_date AS createDate,
                        sot.create_by AS createBy,
                        sot.modified_date AS modifiedDate,
                        sot.update_by AS updateBy,
                        sot.version AS version,
                        sot.status AS status,

                        /* Remaining Info — chỉ totalQuantity/usedQuantity là số thật, dùng để tính remainingQuantity.
                         * draftQuantity/otherDraftQuantity/otherUsedQuantity LUÔN LUÔN = 0 (literal, không SELECT
                         * từ CTE/bảng nào) — giữ 3 cột này chỉ để khớp shape SoTransactionProjection/RemainingInfo
                         * dùng chung với searchForDO (nơi chúng có ý nghĩa thật: SL "nháp" từ do_transaction/
                         * do_header status=5). Luồng PO không có khái niệm "nháp" nên không tính, đừng nhầm là bug
                         * hay input để migrate logic — không có data nào làm 3 cột này khác 0 ở query này. */
                        sot.quantity AS totalQuantity,
                        0 AS draftQuantity,
                        COALESCE(u_t.total_used, 0) AS usedQuantity,
                        0 AS otherDraftQuantity,
                        0 AS otherUsedQuantity,

                        /* remaining = SL trên SO - SL đã bị PO khác phân bổ */
                        sot.quantity - COALESCE(u_t.total_used, 0)
                            AS remainingQuantity

                    FROM {h-schema}so_transaction sot
                    JOIN {h-schema}so_header soh ON soh.id = sot.header_id AND soh.company_id = sot.company_id
                    LEFT JOIN used_total u_t ON u_t.ref_id = sot.id

                    WHERE sot.company_id = :cid
                      AND soh.status = :approvedStatus
                      AND (:itemId IS NULL OR sot.item_id = :itemId)
                      AND (:status = -1 OR sot.status = :status)
                      AND (
                            :remainingStock = FALSE OR
                            (sot.quantity - COALESCE(u_t.total_used, 0)) > 0
                      )
                    ORDER BY sot.id
                    """,
            nativeQuery = true
    )
    List<SoTransactionProjection> searchForRefPO(
            @Param("cid") Long cid,
            @Param("itemId") Long itemId,
            @Param("approvedStatus") Integer approvedStatus,
            @Param("remainingStock") boolean remainingStock,
            @Param("status") Integer status
    );

    Optional<SoTransaction> findByCompanyIdAndId(Long cid, Long id);

    Stream<SoTransaction> findByCompanyIdAndHeaderId(Long cid, Long headerId);

    Stream<SoTransaction> findByCompanyIdAndIdIn(Long cid, Set<Long> ids);

    // Match SAP SO status update — header.sap_so_doc + line code suffix (so_transaction.code = headerCode-NNN).
    // Native vì JPQL SUBSTRING với 2 arg Hibernate dịch không đúng PostgreSQL substring(str, start).
    @Query(value = """
            SELECT t.* FROM scm_so_service.so_transaction t
            JOIN scm_so_service.so_header h ON h.id = t.header_id AND h.company_id = t.company_id
            WHERE t.company_id = :cid AND t.status = 1
              AND h.sap_so_doc = :sapSoDoc
              AND CAST(SUBSTRING(t.code, LENGTH(t.code) - 2) AS int) = :soItem
            """, nativeQuery = true)
    List<SoTransaction> findBySapStatusKey(@Param("cid") Long cid,
                                           @Param("sapSoDoc") String sapSoDoc,
                                           @Param("soItem") Integer soItem);

    @Query("""
            SELECT t.companyId AS companyId, h.sapSoDoc AS sapSoDoc, t.code AS code, t.id AS id
            FROM SoTransaction t, SoHeader h
            WHERE t.companyId = :cid AND t.status = 1
              AND h.companyId = :cid AND h.id = t.headerId
              AND h.sapSoDoc IS NOT NULL AND h.sapSoDoc <> ''
              AND (t.sapStatus IS NULL OR t.sapStatus IN ('P'))
            """)
    List<Map<String, Object>> findPendingSapStatusItems(@Param("cid") Long cid);

    @Query("""
            SELECT NEW com.xdp.so.dto.SoTransactionDTO(
                sot.id, sot.code, soh.id, soh.code, sot.itemId, sot.itemName, sot.siteId, sot.warehouseId, sot.locationId,
                sot.unit, sot.taxCode, sot.taxRate, sot.quantity, sot.unitCost, sot.priceRuleId, sot.originalPrice, sot.sellingPrice,
                sot.discountRuleId, sot.discountValue, sot.discountAmount, sot.discountPrice,
                sot.totalAmountBeforeTax, sot.totalAmountAfterTax, sot.description, sot.data,
                sot.companyId, sot.createDate, sot.createBy, sot.modifiedDate, sot.updateBy, sot.version, sot.status
            )
            FROM SoTransaction sot
            JOIN SoHeader soh ON sot.headerId = soh.id AND soh.companyId = sot.companyId
            WHERE sot.companyId = :cid
              AND (soh.id = :headerId)
            """)
    Stream<SoTransactionDTO> getSoTransactionDTOsBy(
            @Param("cid") Long cid,
            @Param("headerId") Long headerId
    );

    @Query("""
            SELECT NEW com.xdp.so.dto.SoTransactionDTO(
                sot.id, sot.code, soh.id, soh.code, sot.itemId, sot.itemName, sot.siteId, sot.warehouseId,
                sot.unit, sot.taxCode, sot.taxRate, sot.quantity, sot.unitCost, sot.priceRuleId, sot.originalPrice, sot.sellingPrice,
                sot.discountRuleId, sot.discountValue, sot.discountAmount, sot.discountPrice,
                sot.totalAmountBeforeTax, sot.totalAmountAfterTax, sot.description, sot.data,
                sot.companyId, sot.createDate, sot.createBy, sot.modifiedDate, sot.updateBy, sot.version, sot.status
            )
            FROM SoTransaction sot
            JOIN SoHeader soh ON sot.headerId = soh.id
            WHERE sot.companyId = :cid
              AND (soh.code = :headerCode)
              AND (-1 = :status OR sot.status = :status)
            """)
    Stream<SoTransactionDTO> getSoTransactionDTOsBy(
            @Param("cid") Long cid,
            @Param("headerCode") String headerCode,
            @Param("status") Integer status
    );

    @Query("""
            SELECT NEW com.xdp.so.dto.SoTransactionDTO(
                sot.id, sot.code, soh.id, soh.code, sot.itemId, sot.itemName, sot.siteId, sot.warehouseId,
                sot.unit, sot.taxCode, sot.taxRate, sot.quantity, sot.unitCost, sot.priceRuleId, sot.originalPrice, sot.sellingPrice,
                sot.discountRuleId, sot.discountValue, sot.discountAmount, sot.discountPrice,
                sot.totalAmountBeforeTax, sot.totalAmountAfterTax, sot.description, sot.data,
                sot.companyId, sot.createDate, sot.createBy, sot.modifiedDate, sot.updateBy, sot.version, sot.status
            )
            FROM SoTransaction sot
            JOIN SoHeader soh ON sot.headerId = soh.id
            WHERE sot.companyId = :cid
              AND (-1 = :headerId OR sot.headerId = :headerId)
              AND (-1 IN :ids OR sot.id IN :ids)
              AND (-1 IN :headerIds OR sot.headerId IN :headerIds)
              AND (-1 = :status OR sot.status = :status)
            """)
    Stream<SoTransactionDTO> getSoTransactionDTOsBy(
            @Param("cid") Long cid,
            @Param("headerId") Long headerId,
            @Param("ids") Set<Long> ids,
            @Param("headerIds") Set<Long> headerIds,
            @Param("status") Integer status
    );

    @Query("""
            SELECT NEW com.xdp.so.dto.SoTransactionDTO(
                sot.id, sot.code, soh.id, soh.code, sot.itemId, sot.itemName, sot.siteId, sot.warehouseId,
                sot.unit, sot.taxCode, sot.taxRate, sot.quantity, sot.unitCost, sot.priceRuleId, sot.originalPrice, sot.sellingPrice,
                sot.discountRuleId, sot.discountValue, sot.discountAmount, sot.discountPrice,
                sot.totalAmountBeforeTax, sot.totalAmountAfterTax, sot.description, sot.data,
                sot.companyId, sot.createDate, sot.createBy, sot.modifiedDate, sot.updateBy, sot.version, sot.status
            )
            FROM SoTransaction sot
            JOIN SoHeader soh ON sot.headerId = soh.id
            WHERE sot.companyId = :cid
              AND (sot.headerId = :headerId)
              AND (-1 IN :ignoreIds OR sot.id NOT IN :ignoreIds)
            """)
    Stream<SoTransactionDTO> getSoTransactionDTOsBy(
            @Param("cid") Long cid,
            @Param("headerId") Long headerId,
            @Param("ignoreIds") Set<Long> ignoreIds
    );

    @Query("""
            SELECT sot
            FROM SoTransaction sot
            JOIN SoHeader soh ON sot.headerId = soh.id
            WHERE sot.companyId = :cid
              AND (sot.headerCode = :headerCode)
              AND (sot.code = :transCode)
            """)
    Optional<SoTransaction> getSoTransaction(
            @Param("cid") Long cid,
            @Param("headerCode") String headerCode,
            @Param("transCode") String transCode
    );

    /**
     * Báo cáo doanh số theo người bán hàng: SO đã duyệt (status = 1) trong khoảng Ngày chứng từ,
     * nhóm theo Nhân viên (requester) > Mặt hàng (+ ĐVT) > Loại tiền, cộng dồn Số lượng và Doanh số.
     */
    @Query("""
            SELECT NEW com.xdp.so.dto.response.SalesBySalespersonReportRow(
                soh.requester, sot.itemId, MAX(sot.itemName), sot.unit, soh.currency,
                SUM(COALESCE(sot.quantity, 0)),
                SUM(COALESCE(sot.totalAmountAfterTax, 0)),
                SUM(COALESCE(sot.totalAmountAfterTax, 0) * COALESCE(soh.exchangeRate, 1))
            )
            FROM SoTransaction sot
            JOIN SoHeader soh ON soh.id = sot.headerId AND soh.companyId = sot.companyId
            WHERE sot.companyId = :cid
              AND soh.status = 1
              AND (soh.documentDate >= COALESCE(:fromDate, soh.documentDate))
              AND (soh.documentDate <= COALESCE(:toDate, soh.documentDate))
              AND ('#' IN :requesters OR soh.requester IN :requesters)
              AND ('#' IN :currencies OR soh.currency IN :currencies)
            GROUP BY soh.requester, sot.itemId, sot.unit, soh.currency
            ORDER BY soh.requester, sot.itemId, sot.unit, soh.currency
            """)
    List<SalesBySalespersonReportRow> salesBySalespersonReport(
            @Param("cid") Long cid,
            @Param("fromDate") Instant fromDate,
            @Param("toDate") Instant toDate,
            @Param("requesters") Set<String> requesters,
            @Param("currencies") Set<String> currencies
    );

    /**
     * Báo cáo doanh số theo khách hàng: SO đã duyệt (status = 1) trong khoảng Ngày chứng từ,
     * nhóm theo Khách hàng > Mặt hàng (+ ĐVT) > Loại tiền, cộng dồn Số lượng và Doanh số.
     */
    @Query("""
            SELECT NEW com.xdp.so.dto.response.SalesByCustomerReportRow(
                soh.customerCode, sot.itemId, MAX(sot.itemName), sot.unit, soh.currency,
                SUM(COALESCE(sot.quantity, 0)),
                SUM(COALESCE(sot.totalAmountAfterTax, 0)),
                SUM(COALESCE(sot.totalAmountAfterTax, 0) * COALESCE(soh.exchangeRate, 1))
            )
            FROM SoTransaction sot
            JOIN SoHeader soh ON soh.id = sot.headerId AND soh.companyId = sot.companyId
            WHERE sot.companyId = :cid
              AND soh.status = 1
              AND (soh.documentDate >= COALESCE(:fromDate, soh.documentDate))
              AND (soh.documentDate <= COALESCE(:toDate, soh.documentDate))
              AND ('#' IN :customerCodes OR soh.customerCode IN :customerCodes)
              AND ('#' IN :currencies OR soh.currency IN :currencies)
            GROUP BY soh.customerCode, sot.itemId, sot.unit, soh.currency
            ORDER BY soh.customerCode, sot.itemId, sot.unit, soh.currency
            """)
    List<SalesByCustomerReportRow> salesByCustomerReport(
            @Param("cid") Long cid,
            @Param("fromDate") Instant fromDate,
            @Param("toDate") Instant toDate,
            @Param("customerCodes") Set<String> customerCodes,
            @Param("currencies") Set<String> currencies
    );

    /**
     * Báo cáo thực hiện đơn bán hàng — 1 dòng / 1 dòng hàng SO.
     * issuedQuantity = tổng SL các dòng DO có refId = dòng SO và DO đã duyệt (status = 1 → đã sync kho, hàng đã xuất).
     * Lọc Tiến độ dựa trên cùng subquery issuedQuantity.
     */
    @Query("""
            SELECT NEW com.xdp.so.dto.response.SoExecutionReportRow(
                soh.id, soh.code, soh.documentDate, soh.type, soh.customerCode,
                soh.currency, soh.exchangeRate, soh.status,
                sot.id, sot.itemId, sot.itemName, sot.warehouseId, sot.unit, sot.quantity,
                (SELECT COALESCE(SUM(dot.quantity), 0)
                   FROM DoTransaction dot JOIN DoHeader doh ON doh.id = dot.headerId AND doh.companyId = dot.companyId
                  WHERE dot.companyId = :cid AND dot.refId = sot.id AND doh.status = 1)
            )
            FROM SoTransaction sot
            JOIN SoHeader soh ON soh.id = sot.headerId AND soh.companyId = sot.companyId
            WHERE sot.companyId = :cid
              AND (soh.documentDate >= COALESCE(:fromDate, soh.documentDate))
              AND (soh.documentDate <= COALESCE(:toDate, soh.documentDate))
              AND (-1 IN :warehouseIds OR sot.warehouseId IN :warehouseIds)
              AND ('#' IN :types OR soh.type IN :types)
              AND ('#' IN :customerCodes OR soh.customerCode IN :customerCodes)
              AND ('#' IN :currencies OR soh.currency IN :currencies)
              AND (-1 IN :itemIds OR sot.itemId IN :itemIds)
              AND ('#' IN :progresses
                   OR ('NOT_ISSUED' IN :progresses AND
                        (SELECT COALESCE(SUM(d1.quantity), 0)
                           FROM DoTransaction d1 JOIN DoHeader h1 ON h1.id = d1.headerId AND h1.companyId = d1.companyId
                          WHERE d1.companyId = :cid AND d1.refId = sot.id AND h1.status = 1) = 0)
                   OR ('PARTIAL' IN :progresses AND
                        (SELECT COALESCE(SUM(d2.quantity), 0)
                           FROM DoTransaction d2 JOIN DoHeader h2 ON h2.id = d2.headerId AND h2.companyId = d2.companyId
                          WHERE d2.companyId = :cid AND d2.refId = sot.id AND h2.status = 1) > 0
                        AND
                        (SELECT COALESCE(SUM(d3.quantity), 0)
                           FROM DoTransaction d3 JOIN DoHeader h3 ON h3.id = d3.headerId AND h3.companyId = d3.companyId
                          WHERE d3.companyId = :cid AND d3.refId = sot.id AND h3.status = 1) < COALESCE(sot.quantity, 0))
                   OR ('COMPLETED' IN :progresses AND
                        (SELECT COALESCE(SUM(d4.quantity), 0)
                           FROM DoTransaction d4 JOIN DoHeader h4 ON h4.id = d4.headerId AND h4.companyId = d4.companyId
                          WHERE d4.companyId = :cid AND d4.refId = sot.id AND h4.status = 1) >= COALESCE(sot.quantity, 0)
                        AND COALESCE(sot.quantity, 0) > 0)
              )
            ORDER BY soh.documentDate DESC, soh.code DESC, sot.id ASC
            """)
    List<SoExecutionReportRow> soExecutionReport(
            @Param("cid") Long cid,
            @Param("fromDate") Instant fromDate,
            @Param("toDate") Instant toDate,
            @Param("warehouseIds") Set<Long> warehouseIds,
            @Param("types") Set<String> types,
            @Param("customerCodes") Set<String> customerCodes,
            @Param("currencies") Set<String> currencies,
            @Param("itemIds") Set<Long> itemIds,
            @Param("progresses") Set<String> progresses
    );

    /**
     * DO tham chiếu các dòng SO: [soTransactionId, doHeaderId, doHeaderCode] — bỏ DO đã từ chối (3) / huỷ (4).
     */
    @Query("""
            SELECT DISTINCT dot.refId, doh.id, doh.code
            FROM DoTransaction dot
            JOIN DoHeader doh ON doh.id = dot.headerId AND doh.companyId = dot.companyId
            WHERE dot.companyId = :cid
              AND dot.refId IN :soTransactionIds
              AND (doh.status IS NULL OR doh.status NOT IN (3, 4))
            ORDER BY doh.code
            """)
    List<Object[]> findDoRefsBySoTransactionIds(
            @Param("cid") Long cid,
            @Param("soTransactionIds") Set<Long> soTransactionIds
    );

}
