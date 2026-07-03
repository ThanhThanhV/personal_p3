package com.xdp.so.repository;

import com.xdp.lib.repo.BaseRepo;
import com.xdp.so.dto.SoTransactionDTO;
import com.xdp.so.dto.projection.SoTransactionProjection;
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

    @Query("""
            SELECT NEW com.xdp.so.dto.SoTransactionDTO(
                sot.id, sot.code, soh.id, soh.code, sot.itemCode, sot.itemName, sot.siteCode, sot.warehouseCode,
                sot.unit, sot.taxCode, sot.taxRate, sot.quantity, sot.unitCost, sot.priceRuleId, sot.sellingPrice,
                sot.discountRuleId, sot.discountValue, sot.discountAmount, sot.discountPrice,
                sot.totalAmountBeforeTax, sot.totalAmountAfterTax, sot.description, sot.data,
                sot.companyId, sot.createDate, sot.createBy, sot.modifiedDate, sot.updateBy, sot.version, sot.status
            )
            FROM SoTransaction sot
            JOIN SoHeader soh ON sot.headerId = soh.id
            WHERE sot.companyId = :cid
              AND (sot.headerId = :headerId)
              AND (:itemCode = '#' OR sot.itemCode = :itemCode)
              AND (:siteCode = '#' OR sot.siteCode = :siteCode)
              AND (:warehouseCode = '#' OR sot.warehouseCode = :warehouseCode)
              AND (:status = -1 OR sot.status = :status)
            """)
    Page<SoTransactionDTO> search(
            @Param("cid") Long cid,
            @Param("headerId") Long headerId,
            @Param("siteCode") String siteCode,
            @Param("warehouseCode") String warehouseCode,
            // @Param("remainingStock") boolean remainingStock,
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
                          AND (:itemCode = '#' OR sot.item_code = :itemCode)
                          AND (:siteCode = '#' OR sot.site_code = :siteCode)
                          AND (:warehouseCode = '#' OR sot.warehouse_code = :warehouseCode)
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
                    
                        sot.item_code AS itemCode,
                        sot.item_name AS itemName,
                    
                        sot.site_code AS siteCode,
                        sot.warehouse_code AS warehouseCode,
                    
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
                    LEFT JOIN po_total p_t ON p_t.ref_id = sot.id
                    LEFT JOIN draft_total d_t ON d_t.ref_id = sot.id
                    LEFT JOIN draft_other d_o ON d_o.ref_id = sot.id
                    LEFT JOIN used_total u_t ON u_t.ref_id = sot.id
                    LEFT JOIN used_other u_o ON u_o.ref_id = sot.id
                    
                    WHERE sot.company_id = :cid
                      AND sot.header_id = :headerId
                      AND (:itemCode = '#' OR sot.item_code = :itemCode)
                      AND (:siteCode = '#' OR sot.site_code = :siteCode)
                      AND (:warehouseCode = '#' OR sot.warehouse_code = :warehouseCode)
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
                      AND (:itemCode = '#' OR sot.item_code = :itemCode)
                      AND (:siteCode = '#' OR sot.site_code = :siteCode)
                      AND (:warehouseCode = '#' OR sot.warehouse_code = :warehouseCode)
                      AND (:status = -1 OR sot.status = :status)
                    """,
            nativeQuery = true
    )
    Page<SoTransactionProjection> searchForDO(
            @Param("cid") Long cid,
            @Param("headerId") Long headerId,
            @Param("itemCode") String itemCode,
            @Param("siteCode") String siteCode,
            @Param("warehouseCode") String warehouseCode,
            @Param("remainingStock") boolean remainingStock,
            @Param("status") Integer status,
            Pageable pageable
    );

    @Query("""
            SELECT NEW com.xdp.so.dto.SoTransactionDTO(
                sot.id, sot.code, soh.id, soh.code, sot.itemCode, sot.itemName, sot.siteCode, sot.warehouseCode,
                sot.unit, sot.taxCode, sot.taxRate, sot.quantity, sot.unitCost, sot.priceRuleId, sot.sellingPrice,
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
              AND (:itemCode = '#' OR sot.itemCode = :itemCode)
            """)
    Page<SoTransactionDTO> searchBy(
            @Param("cid") Long cid,
            @Param("keyword") String keyword,
            @Param("itemCode") String itemCode,
            @Param("status") Integer status,
            Pageable pageable
    );

    @Query("""
            SELECT NEW com.xdp.so.dto.SoTransactionDTO(
                sot.id, sot.code, soh.id, soh.code, sot.itemCode, sot.itemName, sot.siteCode, sot.warehouseCode,
                sot.unit, sot.taxCode, sot.taxRate, sot.quantity, sot.unitCost, sot.priceRuleId, sot.sellingPrice,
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
                sot.id, sot.code, soh.id, soh.code, sot.itemCode, sot.itemName, sot.siteCode, sot.warehouseCode,
                sot.unit, sot.taxCode, sot.taxRate, sot.quantity, sot.unitCost, sot.priceRuleId, sot.sellingPrice,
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
                sot.id, sot.code, soh.id, soh.code, sot.itemCode, sot.itemName, sot.siteCode, sot.warehouseCode,
                sot.unit, sot.taxCode, sot.taxRate, sot.quantity, sot.unitCost, sot.priceRuleId, sot.sellingPrice,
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
                sot.itemCode, sot.itemName,
                sot.siteCode, sot.warehouseCode, sot.unit,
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

    // boolean existsByCompanyIdAndHeaderId(Long cid, Long headerId);

    // void deleteByCompanyIdAndIdIn(Long cid, Set<Long> ids);

    /*@Query("""
            SELECT sot
            FROM SoTransaction sot
            WHERE sot.companyId = :cid
              AND (sot.headerId = :headerId)
              AND (-1 IN :ignoreIds OR sot.id NOT IN :ignoreIds)
            """)
    Stream<SoTransaction> getSoTransactionBy(
            @Param("cid") Long cid,
            @Param("headerId") Long headerId,
            @Param("ignoreIds") Set<Long> ignoreIds
    );*/

    @Query("""
            SELECT NEW com.xdp.so.dto.SoTransactionDTO(
                sot.id, sot.code, soh.id, soh.code, sot.itemCode, sot.itemName, sot.siteCode, sot.warehouseCode,
                sot.unit, sot.taxCode, sot.taxRate, sot.quantity, sot.unitCost, sot.priceRuleId, sot.sellingPrice,
                sot.discountRuleId, sot.discountValue, sot.discountAmount, sot.discountPrice,
                sot.totalAmountBeforeTax, sot.totalAmountAfterTax, sot.description, sot.data,
                sot.companyId, sot.createDate, sot.createBy, sot.modifiedDate, sot.updateBy, sot.version, sot.status
            )
            FROM SoTransaction sot
            JOIN SoHeader soh ON sot.headerId = soh.id
            WHERE sot.companyId = :cid
              AND (soh.id = :headerId)
            """)
    Stream<SoTransactionDTO> getSoTransactionDTOsBy(
            @Param("cid") Long cid,
            @Param("headerId") Long headerId
    );

    @Query("""
            SELECT NEW com.xdp.so.dto.SoTransactionDTO(
                sot.id, sot.code, soh.id, soh.code, sot.itemCode, sot.itemName, sot.siteCode, sot.warehouseCode,
                sot.unit, sot.taxCode, sot.taxRate, sot.quantity, sot.unitCost, sot.priceRuleId, sot.sellingPrice,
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
                sot.id, sot.code, soh.id, soh.code, sot.itemCode, sot.itemName, sot.siteCode, sot.warehouseCode,
                sot.unit, sot.taxCode, sot.taxRate, sot.quantity, sot.unitCost, sot.priceRuleId, sot.sellingPrice,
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

    /*@Query("""
            SELECT NEW com.xdp.so.dto.SoTransactionDTO(
                sot.id, sot.code, soh.id, soh.code, sot.itemCode, sot.itemName, sot.siteCode, sot.warehouseCode,
                sot.unit, sot.taxCode, sot.taxRate, sot.quantity, sot.unitCost, sot.priceRuleId, sot.sellingPrice,
                sot.discountRuleId, sot.discountValue, sot.discountAmount, sot.discountPrice,
                sot.totalAmountBeforeTax, sot.totalAmountAfterTax, sot.description, sot.data,
                sot.companyId, sot.createDate, sot.createBy, sot.modifiedDate, sot.updateBy, sot.version, sot.status
            )
            FROM SoTransaction sot
            JOIN SoHeader soh ON sot.headerId = soh.id
            WHERE sot.companyId = :cid
              AND (-1 IN :headerIds OR sot.headerId IN :headerIds)
              AND (-1 IN :ignoreIds OR sot.id NOT IN :ignoreIds)
              AND (-1 = :status OR sot.status = :status)
            """)
    Stream<SoTransactionDTO> getSoTransactionDTOsBy(
            @Param("cid") Long cid,
            @Param("headerIds") Set<Long> headerIds,
            @Param("ignoreIds") Set<Long> ignoreIds,
            @Param("status") Integer status
    );*/

    @Query("""
            SELECT NEW com.xdp.so.dto.SoTransactionDTO(
                sot.id, sot.code, soh.id, soh.code, sot.itemCode, sot.itemName, sot.siteCode, sot.warehouseCode,
                sot.unit, sot.taxCode, sot.taxRate, sot.quantity, sot.unitCost, sot.priceRuleId, sot.sellingPrice,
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

    /*@Query("""
                SELECT COALESCE(SUM(sot.totalAmount), 0), COALESCE(SUM(sot.discount), 0)
                FROM SoTransaction sot
                WHERE sot.companyId = :cid
                  AND sot.headerId = :headerId
                  AND (:ignoreIds IS NULL OR sot.id NOT IN :ignoreIds)
            """)
    Object[] getTotalAndDiscount(@Param("cid") Long cid,
                                 @Param("headerId") Long headerId,
                                 @Param("ignoreIds") Set<Long> ignoreIds);*/

}
