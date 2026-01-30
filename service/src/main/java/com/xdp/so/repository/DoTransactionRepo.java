package com.xdp.so.repository;

import com.xdp.lib.repo.BaseRepo;
import com.xdp.so.dto.DoTransactionDTO;
import com.xdp.so.dto.projection.DoTransactionProjection;
import com.xdp.so.model.DoTransaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Date;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

@Repository
public interface DoTransactionRepo extends BaseRepo<DoTransaction, Long> {

    @Query("""
            SELECT NEW com.xdp.so.dto.DoTransactionDTO(
                dot.id, dot.code, doh.id, doh.code,
                dot.refId, dot.refCode, dot.refHeaderCode,
                dot.itemId, dot.itemCode, dot.itemName, dot.siteId, dot.warehouseId, dot.unit,
                dot.quantity, dot.unitCost, dot.taxCode, dot.amountBeforeTax, dot.amountAfterTax,
                dot.discount, dot.totalAmount, dot.totalTaxAmount, dot.description,
                dot.companyId, dot.createDate, dot.createBy, dot.modifiedDate,
                dot.updateBy, dot.version, dot.status
            )
            FROM DoTransaction dot
            JOIN DoHeader doh ON dot.headerId = doh.id
            LEFT JOIN SoTransaction sot ON dot.refId = sot.id
            LEFT JOIN (
                SELECT ru.sourceTransId AS sid,
                       SUM(ru.quantity) AS usedQuantity
                FROM RefUsage ru
                WHERE ru.sourceType = 'DO' AND ru.targetType = 'INV-GI'
                GROUP BY ru.sourceTransId
            ) r ON r.sid = dot.id
            WHERE dot.companyId = :cid
              AND (dot.headerId = :headerId)
              AND (:itemId = -1L OR dot.itemId = :itemId)
              AND (:siteId = -1L OR dot.siteId = :siteId)
              AND (:warehouseId = -1L OR dot.warehouseId = :warehouseId)
              AND (:status = -1 OR dot.status = :status)
              AND (
                  :remainingStock = FALSE OR
                  (dot.quantity - COALESCE(r.usedQuantity, 0)) > 0
              )
            """)
    Page<DoTransactionDTO> search(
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
            SELECT DISTINCT NEW com.xdp.so.dto.DoTransactionDTO(
                dot.id, dot.code, doh.id, doh.code,
                dot.refId, dot.refCode, dot.refHeaderCode,
                dot.itemId, dot.itemCode, dot.itemName, dot.siteId, dot.warehouseId, dot.unit,
                dot.quantity, dot.unitCost, dot.taxCode, dot.amountBeforeTax, dot.amountAfterTax,
                dot.discount, dot.totalAmount, dot.totalTaxAmount, dot.description,
                dot.companyId, dot.createDate, dot.createBy, dot.modifiedDate,
                dot.updateBy, dot.version, dot.status
            )
            FROM DoTransaction dot
            INNER JOIN DoHeader doh ON dot.headerId = doh.id
            LEFT JOIN SoTransaction sot ON dot.refId = sot.id
            INNER JOIN SoHeader soh ON soh.id = sot.headerId
            WHERE dot.companyId = :cid
              AND ('#' IN :customerCodes OR doh.customerCode IN :customerCodes)
              AND ('#' IN :soHeaderCodes OR doh.code IN :soHeaderCodes)
              AND ('#' IN :doHeaderCodes OR doh.code IN :doHeaderCodes)
              AND (doh.transDate >= COALESCE(:fromTransDate, doh.transDate))
              AND (doh.transDate <= COALESCE(:toTransDate, doh.transDate))
              AND (-1 = :status OR doh.status = :status)
            """)
    Stream<DoTransactionDTO> getListBy(
            @Param("cid") Long cid,
            @Param("customerCodes") Set<String> customerCodes,
            @Param("soHeaderCodes") Set<String> soHeaderCodes,
            @Param("doHeaderCodes") Set<String> doHeaderCodes,
            @Param("fromTransDate") Date fromTransDate,
            @Param("toTransDate") Date toTransDate,
            @Param("status") Integer status
    );

    Optional<DoTransaction> findByCompanyIdAndId(Long cid, Long id);

    Stream<DoTransaction> findByCompanyIdAndIdIn(Long cid, Set<Long> ids);

    Stream<DoTransaction> findByCompanyIdAndCodeIn(Long cid, Set<String> codes);

    Stream<DoTransaction> findByCompanyIdAndHeaderId(Long cid, Long headerId);

    boolean existsByCompanyIdAndHeaderId(Long cid, Long headerId);

    void deleteByCompanyIdAndIdIn(Long cid, Set<Long> ids);

    @Query(
            value = """
                    WITH 
                        /* 1) Lấy toàn bộ ref_id của header hiện tại */
                        base_ref AS MATERIALIZED (
                            SELECT DISTINCT ref_id
                            FROM scm_so_service.do_transaction
                            WHERE company_id = :cid
                              AND header_id = :headerId
                        ),

                        /* 2) Tổng draft tất cả DO status=5 CHỈ ref liên quan */
                        draft_total AS MATERIALIZED (
                            SELECT 
                                dot.ref_id,
                                SUM(dot.quantity) AS total_draft
                            FROM scm_so_service.do_transaction dot
                            JOIN scm_so_service.do_header doh 
                                ON doh.id = dot.header_id
                            WHERE doh.status = 5
                              AND EXISTS (
                                    SELECT 1
                                    FROM base_ref br
                                    WHERE br.ref_id = dot.ref_id
                                )
                            GROUP BY dot.ref_id
                        ),

                        /* 3) Draft của chính DO hiện tại */
                        draft_other AS MATERIALIZED (
                            SELECT 
                                dot.ref_id,
                                dot.header_id,
                                SUM(dot.quantity) AS draft_qty
                            FROM scm_so_service.do_transaction dot
                            JOIN scm_so_service.do_header doh 
                                ON doh.id = dot.header_id
                            WHERE doh.status = 5
                              AND dot.header_id = :headerId
                              AND EXISTS (
                                    SELECT 1
                                    FROM base_ref br
                                    WHERE br.ref_id = dot.ref_id
                                )
                            GROUP BY dot.ref_id, dot.header_id
                        ),

                        /* 4) Tổng USED của SO → DO CHỈ ref liên quan */
                        used_total AS MATERIALIZED (
                            SELECT 
                                ru.source_trans_id AS ref_id,
                                SUM(ru.quantity) AS total_used
                            FROM scm_so_service.ref_usage ru
                            WHERE ru.source_type = 'SO'
                              AND ru.target_type = 'DO'
                              AND EXISTS (
                                    SELECT 1 
                                    FROM base_ref br 
                                    WHERE br.ref_id = ru.source_trans_id
                                )
                            GROUP BY ru.source_trans_id
                        ),

                        /* 5) USED thuộc đúng DO này */
                        used_other AS MATERIALIZED (
                            SELECT 
                                ru.source_trans_id AS ref_id,
                                ru.target_trans_id AS dot_id,
                                SUM(ru.quantity) AS used_qty
                            FROM scm_so_service.ref_usage ru
                            WHERE ru.source_type = 'SO'
                              AND ru.target_type = 'DO'
                              AND EXISTS (
                                    SELECT 1 
                                    FROM base_ref br 
                                    WHERE br.ref_id = ru.source_trans_id
                                )
                            GROUP BY ru.source_trans_id, ru.target_trans_id
                        ),

                        /* 6) Tổng SO Quantity CHỈ ref liên quan */
                        so_total AS MATERIALIZED (
                            SELECT 
                                sot.id AS ref_id,
                                SUM(sot.quantity) AS total_quantity
                            FROM scm_so_service.so_transaction sot
                            WHERE EXISTS (
                                    SELECT 1
                                    FROM base_ref br
                                    WHERE br.ref_id = sot.id
                                )
                            GROUP BY sot.id
                        )

                    SELECT 
                        /* ---- DO Transaction ---- */
                        dot.id AS id,
                        dot.code AS code,
                        dot.header_id AS headerId,
                        dot.header_code AS headerCode,

                        dot.ref_id AS refId,
                        dot.ref_code AS refCode,
                        dot.ref_header_code AS refHeaderCode,

                        dot.item_id AS itemId,
                        dot.item_code AS itemCode,
                        dot.item_name AS itemName,

                        dot.site_id AS siteId,
                        dot.warehouse_id AS warehouseId,

                        dot.unit AS unit,
                        dot.quantity AS quantity,
                        dot.unit_cost AS unitCost,
                        dot.total_amount AS totalAmount,
                        
                        dot.tax_code AS taxCode,
                        dot.amount_before_tax AS amountBeforeTax,
                        dot.amount_after_tax AS amountAfterTax,
                        dot.discount AS discount,
                        dot.total_tax_amount AS totalTaxAmount,

                        dot.description AS description,

                        dot.company_id AS companyId,
                        dot.create_date AS createDate,
                        dot.create_by AS createBy,
                        dot.modified_date AS modifiedDate,
                        dot.update_by AS updateBy,
                        dot.version AS version,
                        dot.status AS status,

                        /* ---- Remaining Info ---- */

                        /* Tổng quantity của SO */
                        COALESCE(so.total_quantity, 0) AS totalQuantity,

                        /* Draft tổng của các GR khác */
                        COALESCE(d_t.total_draft, 0) AS draftQuantity,

                        /* Used tổng */
                        COALESCE(u_t.total_used, 0) AS usedQuantity,

                        /* Draft other */
                        GREATEST(
                            COALESCE(d_t.total_draft, 0) 
                            - COALESCE(d_o.draft_qty, 0),
                            0
                        ) AS otherDraftQuantity,

                        /* Used other */
                        GREATEST(
                            COALESCE(u_t.total_used, 0) 
                            - COALESCE(u_o.used_qty, 0),
                            0
                        ) AS otherUsedQuantity

                    FROM scm_so_service.do_transaction dot
                    LEFT JOIN so_total so 
                        ON so.ref_id = dot.ref_id
                    LEFT JOIN draft_total d_t 
                        ON d_t.ref_id = dot.ref_id
                    LEFT JOIN draft_other d_o 
                        ON d_o.ref_id = dot.ref_id 
                       AND d_o.header_id = dot.header_id
                    LEFT JOIN used_total u_t 
                        ON u_t.ref_id = dot.ref_id
                    LEFT JOIN used_other u_o 
                        ON u_o.ref_id = dot.ref_id
                       AND u_o.dot_id = dot.id

                    WHERE dot.company_id = :cid
                      AND dot.header_id = :headerId
                    """,
            nativeQuery = true
    )
    Stream<DoTransactionProjection> findByHeaderId(
            @Param("cid") Long cid,
            @Param("headerId") Long headerId
    );

    @Query("""
            SELECT dot
            FROM DoTransaction dot
            WHERE dot.companyId = :cid
              AND (dot.headerId = :headerId)
              AND (-1 IN :ignoreIds OR dot.id NOT IN :ignoreIds)
            """)
    Stream<DoTransaction> getDoTransactionBy(
            @Param("cid") Long cid,
            @Param("headerId") Long headerId,
            @Param("ignoreIds") Set<Long> ignoreIds
    );

    @Query("""
            SELECT NEW com.xdp.so.dto.DoTransactionDTO(
                dot.id, dot.code, doh.id, doh.code,
                dot.refId, dot.refCode, dot.refHeaderCode,
                dot.itemId, dot.itemCode, dot.itemName, dot.siteId, dot.warehouseId, dot.unit,
                dot.quantity, dot.unitCost, dot.taxCode, dot.amountBeforeTax, dot.amountAfterTax,
                dot.discount, dot.totalAmount, dot.totalTaxAmount, dot.description,
                dot.companyId, dot.createDate, dot.createBy, dot.modifiedDate,
                dot.updateBy, dot.version, dot.status
            )
            FROM DoTransaction dot
            JOIN DoHeader doh ON dot.headerId = doh.id
            LEFT JOIN SoTransaction sot ON dot.refId = sot.id
            WHERE dot.companyId = :cid
              AND (dot.code = :code)
              AND (dot.status IN (1, 2, 5))
            """)
    Optional<DoTransactionDTO> getByCode(
            @Param("cid") Long cid,
            @Param("code") String code
    );

    @Query("""
            SELECT NEW com.xdp.so.dto.DoTransactionDTO(
                dot.id, dot.code, doh.id, doh.code,
                dot.refId, dot.refCode, dot.refHeaderCode,
                dot.itemId, dot.itemCode, dot.itemName, dot.siteId, dot.warehouseId, dot.unit,
                dot.quantity, dot.unitCost, dot.taxCode, dot.amountBeforeTax, dot.amountAfterTax,
                dot.discount, dot.totalAmount, dot.totalTaxAmount, dot.description,
                dot.companyId, dot.createDate, dot.createBy, dot.modifiedDate,
                dot.updateBy, dot.version, dot.status
            )
            FROM DoTransaction dot
            JOIN DoHeader doh ON dot.headerId = doh.id
            LEFT JOIN SoTransaction sot ON dot.refId = sot.id
            WHERE dot.companyId = :cid
              AND (dot.code IN :codes)
              AND (dot.status IN (1, 2, 5))
            """)
    Stream<DoTransactionDTO> getByCodes(
            @Param("cid") Long cid,
            @Param("codes") Set<String> codes
    );

    @Query("""
            SELECT NEW com.xdp.so.dto.DoTransactionDTO(
                dot.id, dot.code, doh.id, doh.code,
                dot.refId, dot.refCode, dot.refHeaderCode,
                dot.itemId, dot.itemCode, dot.itemName, dot.siteId, dot.warehouseId, dot.unit,
                dot.quantity, dot.unitCost, dot.taxCode, dot.amountBeforeTax, dot.amountAfterTax,
                dot.discount, dot.totalAmount, dot.totalTaxAmount, dot.description,
                dot.companyId, dot.createDate, dot.createBy, dot.modifiedDate,
                dot.updateBy, dot.version, dot.status
            )
            FROM DoTransaction dot
            JOIN DoHeader doh ON dot.headerId = doh.id
            LEFT JOIN SoTransaction sot ON dot.refId = sot.id
            WHERE dot.companyId = :cid
              AND (dot.id IN :ids)
            """)
    Stream<DoTransactionDTO> getByIds(
            @Param("cid") Long cid,
            @Param("ids") Set<Long> ids
    );

    @Query("""
            SELECT NEW com.xdp.so.dto.DoTransactionDTO(
                dot.id, dot.code, doh.id, doh.code,
                dot.refId, dot.refCode, dot.refHeaderCode,
                dot.itemId, dot.itemCode, dot.itemName, dot.siteId, dot.warehouseId, dot.unit,
                dot.quantity, dot.unitCost, dot.taxCode, dot.amountBeforeTax, dot.amountAfterTax,
                dot.discount, dot.totalAmount, dot.totalTaxAmount, dot.description,
                dot.companyId, dot.createDate, dot.createBy, dot.modifiedDate,
                dot.updateBy, dot.version, dot.status
            )
            FROM DoTransaction dot
            JOIN DoHeader doh ON dot.headerId = doh.id
            WHERE dot.companyId = :cid
              AND (dot.headerId = :headerId)
            """)
    Stream<DoTransactionDTO> getByHeaderId(
            @Param("cid") Long cid,
            @Param("headerId") Long headerId
    );

    @Query("""
            SELECT NEW com.xdp.so.dto.DoTransactionDTO(
                dot.id, dot.code, doh.id, doh.code,
                dot.refId, dot.refCode, dot.refHeaderCode,
                dot.itemId, dot.itemCode, dot.itemName, dot.siteId, dot.warehouseId, dot.unit,
                dot.quantity, dot.unitCost, dot.taxCode, dot.amountBeforeTax, dot.amountAfterTax,
                dot.discount, dot.totalAmount, dot.totalTaxAmount, dot.description,
                dot.companyId, dot.createDate, dot.createBy, dot.modifiedDate,
                dot.updateBy, dot.version, dot.status
            )
            FROM DoTransaction dot
            JOIN DoHeader doh ON dot.headerId = doh.id
            LEFT JOIN SoTransaction sot ON dot.refId = sot.id
            WHERE dot.companyId = :cid
              AND (doh.code = :doHeaderCode)
              AND (-1 = :status OR dot.status = :status)
            """)
    Stream<DoTransactionDTO> getDoTransactionDTOsBy(
            @Param("cid") Long cid,
            @Param("doHeaderCode") String doHeaderCode,
            @Param("status") Integer status
    );

    @Query("""
            SELECT NEW com.xdp.so.dto.DoTransactionDTO(
                dot.id, dot.code, doh.id, doh.code,
                dot.refId, dot.refCode, dot.refHeaderCode,
                dot.itemId, dot.itemCode, dot.itemName, dot.siteId, dot.warehouseId, dot.unit,
                dot.quantity, dot.unitCost, dot.taxCode, dot.amountBeforeTax, dot.amountAfterTax,
                dot.discount, dot.totalAmount, dot.totalTaxAmount, dot.description,
                dot.companyId, dot.createDate, dot.createBy, dot.modifiedDate,
                dot.updateBy, dot.version, dot.status
            )
            FROM DoTransaction dot
            JOIN DoHeader doh ON dot.headerId = doh.id
            LEFT JOIN SoTransaction sot ON dot.refId = sot.id
            WHERE dot.companyId = :cid
              AND (-1 = :headerId OR dot.headerId = :headerId)
              AND (-1 IN :ids OR dot.id IN :ids)
              AND (-1 IN :headerIds OR dot.headerId IN :headerIds)
              AND (-1 = :status OR dot.status = :status)
            """)
    Stream<DoTransactionDTO> getDoTransactionDTOsBy(
            @Param("cid") Long cid,
            @Param("headerId") Long headerId,
            @Param("ids") Set<Long> ids,
            @Param("headerIds") Set<Long> headerIds,
            @Param("status") Integer status
    );

    @Query("""
            SELECT NEW com.xdp.so.dto.DoTransactionDTO(
                dot.id, dot.code, doh.id, doh.code,
                dot.refId, dot.refCode, dot.refHeaderCode,
                dot.itemId, dot.itemCode, dot.itemName, dot.siteId, dot.warehouseId, dot.unit,
                dot.quantity, dot.unitCost, dot.taxCode, dot.amountBeforeTax, dot.amountAfterTax,
                dot.discount, dot.totalAmount, dot.totalTaxAmount, dot.description,
                dot.companyId, dot.createDate, dot.createBy, dot.modifiedDate,
                dot.updateBy, dot.version, dot.status
            )
            FROM DoTransaction dot
            JOIN DoHeader doh ON dot.headerId = doh.id
            LEFT JOIN SoTransaction sot ON dot.refId = sot.id
            WHERE dot.companyId = :cid
              AND (-1 IN :headerId OR doh.id IN :headerId)
              AND (-1 IN :ignoreIds OR dot.id NOT IN :ignoreIds)
            """)
    Stream<DoTransactionDTO> getDoTransactionDTOsBy(
            @Param("cid") Long cid,
            @Param("headerId") Long headerId,
            @Param("ignoreIds") Set<Long> ignoreIds
    );

    @Query("""
            SELECT NEW com.xdp.so.dto.DoTransactionDTO(
                dot.id, dot.code, doh.id, doh.code,
                dot.refId, dot.refCode, dot.refHeaderCode,
                dot.itemId, dot.itemCode, dot.itemName, dot.siteId, dot.warehouseId, dot.unit,
                dot.quantity, dot.unitCost, dot.taxCode, dot.amountBeforeTax, dot.amountAfterTax,
                dot.discount, dot.totalAmount, dot.totalTaxAmount, dot.description,
                dot.companyId, dot.createDate, dot.createBy, dot.modifiedDate,
                dot.updateBy, dot.version, dot.status
            )
            FROM DoTransaction dot
            JOIN DoHeader doh ON dot.headerId = doh.id
            LEFT JOIN SoTransaction sot ON dot.refId = sot.id
            WHERE dot.companyId = :cid
              AND ('#' IN :refCodes OR dot.refCode IN :refCodes)
              AND doh.status = :status
            """)
    Stream<DoTransactionDTO> getByRefCodes(
            @Param("cid") Long cid,
            @Param("refCodes") Set<String> refCodes,
            @Param("status") Integer status
    );

    @Query("""
            SELECT NEW com.xdp.so.dto.DoTransactionDTO(
                dot.id, dot.code, doh.id, doh.code,
                dot.refId, dot.refCode, dot.refHeaderCode,
                dot.itemId, dot.itemCode, dot.itemName, dot.siteId, dot.warehouseId, dot.unit,
                dot.quantity, dot.unitCost, dot.taxCode, dot.amountBeforeTax, dot.amountAfterTax,
                dot.discount, dot.totalAmount, dot.totalTaxAmount, dot.description,
                dot.companyId, dot.createDate, dot.createBy, dot.modifiedDate,
                dot.updateBy, dot.version, dot.status
            )
            FROM DoTransaction dot
            JOIN DoHeader doh ON dot.headerId = doh.id
            LEFT JOIN SoTransaction sot ON dot.refId = sot.id
            WHERE dot.companyId = :cid
              AND (-1 = :siteId OR dot.siteId = :siteId)
              AND (dot.headerId IN :headerIds)
              AND (doh.status = 1)
            """)
    Stream<DoTransactionDTO> getListDataByHeaderIds(
            @Param("cid") Long cid,
            @Param("siteId") Long siteId,
            @Param("headerIds") Set<Long> headerIds
    );

    @Query("""
            SELECT NEW com.xdp.so.dto.DoTransactionDTO(
                dot.id, dot.code, doh.id, doh.code,
                dot.refId, dot.refCode, dot.refHeaderCode,
                dot.itemId, dot.itemCode, dot.itemName, dot.siteId, dot.warehouseId, dot.unit,
                dot.quantity, dot.unitCost, dot.taxCode, dot.amountBeforeTax, dot.amountAfterTax,
                dot.discount, dot.totalAmount, dot.totalTaxAmount, dot.description,
                dot.companyId, dot.createDate, dot.createBy, dot.modifiedDate,
                dot.updateBy, dot.version, dot.status
            )
            FROM DoTransaction dot
            JOIN DoHeader doh ON dot.headerId = doh.id
            LEFT JOIN SoTransaction sot ON dot.refId = sot.id
            WHERE dot.companyId = :cid
              AND (-1 = :siteId OR dot.siteId = :siteId)
              AND (-1 IN :transactionIds OR dot.id IN :transactionIds)
              AND (doh.status = 1)
            """)
    Stream<DoTransactionDTO> getListDataByTransactionIds(
            @Param("cid") Long cid,
            @Param("siteId") Long siteId,
            @Param("transactionIds") Set<Long> transactionIds
    );

}
