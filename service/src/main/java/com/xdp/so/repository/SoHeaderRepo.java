package com.xdp.so.repository;

import com.xdp.lib.repo.BaseRepo;
import com.xdp.so.dto.SoHeaderDTO;
import com.xdp.so.dto.projection.SoHeaderProjection;
import com.xdp.so.dto.projection.TaskCountResponse;
import com.xdp.so.model.SoHeader;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

@Repository
public interface SoHeaderRepo extends BaseRepo<SoHeader, Long> {

    @Query("""
            SELECT NEW com.xdp.so.dto.SoHeaderDTO(
                soh.id, soh.code, soh.name, soh.type, soh.saleGroupId, soh.saleOrgId,
                soh.salesStyle, soh.transCode, soh.transType, soh.transaction,
                soh.customerCode, soh.documentDate, soh.contractNo, soh.debtLimit, soh.applicablePrice, soh.currency, soh.exchangeType,
                soh.exchangeRateEffectDate, soh.exchangeRate, soh.paymentDeadline, soh.shippingDate, soh.invoiceCancelDate,
                soh.totalAmountBeforeTax, soh.totalAmountAfterTax, soh.requester, soh.orderStatus, soh.responsibleId,
                soh.companyId, soh.createDate, soh.createBy, soh.modifiedDate,
                soh.updateBy, soh.version, soh.status, soh.data, soh.configs, soh.cashflowTypeId, soh.paymentMethod, soh.paymentTermId, soh.referenceDocument, soh.isKeepStock
            )
            FROM SoHeader soh
            WHERE soh.companyId = :cid
                 AND (
                        LOWER(CONCAT(COALESCE(soh.code, ''), COALESCE(soh.name, '')))
                        LIKE CONCAT('%', LOWER(:keyword), '%')
                        OR :keyword = '#'
                      )
                 AND ('#' IN :transCodes OR soh.transCode IN :transCodes)
                 AND ('#' IN :types OR soh.type IN :types)
                 AND ('#' IN :customerCodes OR soh.customerCode IN :customerCodes)
                 AND (soh.createDate >= COALESCE(:fromDate, soh.createDate))
                 AND (soh.createDate <= COALESCE(:toDate, soh.createDate))
                 AND (soh.shippingDate IS NULL OR soh.shippingDate >= COALESCE(:fromShippingDate, soh.shippingDate))
                 AND (soh.shippingDate IS NULL OR soh.shippingDate <= COALESCE(:toShippingDate, soh.shippingDate))
                 AND (:fromTotalAmount IS NULL OR :fromTotalAmount = -1 OR soh.totalAmountAfterTax >= :fromTotalAmount)
                 AND (:toTotalAmount IS NULL OR :toTotalAmount = -1 OR soh.totalAmountAfterTax <= :toTotalAmount)
                 AND ('#' IN :creators OR soh.createBy IN :creators)
                 AND (-1 IN :statuses OR soh.status IN :statuses)
                 AND (
                  	:statusWork = -1
                  	OR (:statusWork = 0 AND soh.createBy = :uid)
                  	OR (
                        :statusWork IN (1, 2)
                  		AND (
                  			EXISTS (
                  				SELECT 1
                  				FROM WorkflowTask wt
                  				INNER JOIN WorkflowTaskInvolve wi ON wt.id = wi.taskId
                  				WHERE wt.rootId = soh.id
                  					AND wi.involveType = 'user'
                  					AND wi.role = 'responsible'
                  					AND wi.involveId = :uid
                  					AND (
                                        (:statusWork = 1 AND wt.status = 0)
                                        OR (:statusWork = 2 AND wt.status IN (1, 3))
                                    )
                  			)
                  			OR EXISTS (
                  				SELECT 1
                  				FROM WorkflowTask wt
                  				INNER JOIN WorkflowTaskInvolve wi ON wt.id = wi.taskId
                  				INNER JOIN WorkflowGroup wg ON wi.involveId = wg.code AND wg.companyId = :cid
                  				WHERE wt.rootId = soh.id
                  					AND wi.involveType = 'group'
                  					AND wi.role = 'responsible'
                  					AND function('array_position', wg.involveIds, :uid) IS NOT NULL
                  					AND (
                                        (:statusWork = 1 AND wt.status = 0)
                                        OR (:statusWork = 2 AND wt.status IN (1, 3))
                                    )
                  			)
                  		)
                  	 )
                 )
            ORDER BY soh.createDate DESC
            """)
    Page<SoHeaderDTO> searchWithTask(
            @Param("cid") Long cid,
            @Param("uid") String uid,
            @Param("keyword") String keyword,
            @Param("transCodes") Set<String> transCodes,
            @Param("types") Set<String> types,
            @Param("customerCodes") Set<String> customerCodes,
            @Param("fromDate") Instant fromDate,
            @Param("toDate") Instant toDate,
            @Param("fromShippingDate") Instant fromShippingDate,
            @Param("toShippingDate") Instant toShippingDate,
            @Param("fromTotalAmount") BigDecimal fromTotalAmount,
            @Param("toTotalAmount") BigDecimal toTotalAmount,
            @Param("creators") Set<String> creators,
            @Param("statuses") Set<Integer> statuses,
            @Param("statusWork") Integer statusWork,
            Pageable pageable
    );

    @Query("""
            SELECT NEW com.xdp.so.dto.SoHeaderDTO(
                soh.id, soh.code, soh.name, soh.type, soh.saleGroupId, soh.saleOrgId,
                soh.salesStyle, soh.transCode, soh.transType, soh.transaction,
                soh.customerCode, soh.documentDate, soh.contractNo, soh.debtLimit, soh.applicablePrice, soh.currency, soh.exchangeType,
                soh.exchangeRateEffectDate, soh.exchangeRate, soh.paymentDeadline, soh.shippingDate, soh.invoiceCancelDate,
                soh.totalAmountBeforeTax, soh.totalAmountAfterTax, soh.requester, soh.orderStatus, soh.responsibleId,
                soh.companyId, soh.createDate, soh.createBy, soh.modifiedDate,
                soh.updateBy, soh.version, soh.status, soh.data, soh.configs, soh.cashflowTypeId, soh.paymentMethod, soh.paymentTermId, soh.referenceDocument, soh.isKeepStock
            )
            FROM SoHeader soh
            WHERE soh.companyId = :cid
                 AND (
                        LOWER(CONCAT(COALESCE(soh.code, ''), COALESCE(soh.name, '')))
                        LIKE CONCAT('%', LOWER(:keyword), '%')
                        OR :keyword = '#'
                      )
                 AND ('#' IN :transCodes OR soh.transCode IN :transCodes)
                 AND ('#' IN :types OR soh.type IN :types)
                 AND ('#' IN :customerCodes OR soh.customerCode IN :customerCodes)
                 AND (soh.createDate >= COALESCE(:fromDate, soh.createDate))
                 AND (soh.createDate <= COALESCE(:toDate, soh.createDate))
                 AND (soh.shippingDate IS NULL OR soh.shippingDate >= COALESCE(:fromShippingDate, soh.shippingDate))
                 AND (soh.shippingDate IS NULL OR soh.shippingDate <= COALESCE(:toShippingDate, soh.shippingDate))
                 AND (:fromTotalAmount IS NULL OR :fromTotalAmount = -1 OR soh.totalAmountAfterTax >= :fromTotalAmount)
                 AND (:toTotalAmount IS NULL OR :toTotalAmount = -1 OR soh.totalAmountAfterTax <= :toTotalAmount)
                 AND ('#' IN :creators OR soh.createBy IN :creators)
                 AND (-1 IN :statuses OR soh.status IN :statuses)
                 AND (
                    (EXISTS (
                        SELECT 1
                        FROM Involve i
                        JOIN SoGroup sg ON sg.id = i.entityId
                        WHERE i.companyId = :cid
                            AND i.entity = 'SoGroup'
                            AND i.involveId = :uid
                            AND i.entityId = soh.saleGroupId
                            AND (
                                i.role = 'admin'
                                OR (
                                    i.role = 'member'
                                    AND (
                                        (sg.permission = 'READ_ONLY' AND soh.createBy = :uid)
                                        OR (sg.permission = 'READ_GROUP')
                                    )
                               )
                            )
                        )
                    )
                    OR (soh.requester = :uid)
                    OR (soh.createBy = :uid)
                    OR (EXISTS (
                         SELECT 1
                         FROM WorkflowTask wt
                         INNER JOIN WorkflowTaskInvolve wi ON wt.id = wi.taskId
                         WHERE wt.rootId = soh.id
                            AND wi.involveType = 'user'
                            AND wi.role = 'responsible'
                            AND wi.involveId = :uid
                    ))
                    OR (EXISTS (
                         SELECT 1
                         FROM WorkflowTask wt
                         INNER JOIN WorkflowTaskInvolve wi ON wt.id = wi.taskId
                         INNER JOIN WorkflowGroup wg ON wi.involveId = wg.code AND wg.companyId = :cid
                         WHERE wt.rootId = soh.id
                            AND wi.involveType = 'group'
                            AND wi.role = 'responsible'
                            AND function('array_position', wg.involveIds, :uid) IS NOT NULL
                    ))
                 )
            ORDER BY soh.createDate DESC
            """)
    Page<SoHeaderDTO> searchAll(
            @Param("cid") Long cid,
            @Param("uid") String uid,
            @Param("keyword") String keyword,
            @Param("transCodes") Set<String> transCodes,
            @Param("types") Set<String> types,
            @Param("customerCodes") Set<String> customerCodes,
            @Param("fromDate") Instant fromDate,
            @Param("toDate") Instant toDate,
            @Param("fromShippingDate") Instant fromShippingDate,
            @Param("toShippingDate") Instant toShippingDate,
            @Param("fromTotalAmount") BigDecimal fromTotalAmount,
            @Param("toTotalAmount") BigDecimal toTotalAmount,
            @Param("creators") Set<String> creators,
            @Param("statuses") Set<Integer> statuses,
            Pageable pageable
    );

    @Query(
            value = """
                    SELECT
                        soh.id,
                        soh.code,
                        soh.name,
                        soh.type,
                        soh.sale_group_id,
                        soh.sale_org_id,
                        soh.sales_style,
                        soh.trans_code,
                        soh.trans_type,
                        soh.transaction,
                        soh.customer_code,
                        soh.document_date,
                        soh.contract_no,
                        soh.debt_limit,
                        soh.applicable_price,
                        soh.currency,
                        soh.exchange_type,
                        soh.exchange_rate_effect_date,
                        soh.exchange_rate,
                        soh.payment_deadline,
                        soh.shipping_date,
                        soh.invoice_cancel_date,
                        soh.total_amount_before_tax,
                        soh.total_amount_after_tax,
                        soh.total_amount,
                        soh.requester,
                        soh.order_status,
                        soh.responsible_id,
                        soh.company_id,
                        soh.create_date,
                        soh.create_by,
                        soh.modified_date,
                        soh.update_by,
                        soh.version,
                        soh.status,
                        soh.is_keep_stock AS isKeepStock
                    FROM {h-schema}so_header soh
                    WHERE soh.company_id = :cid
                        AND (
                            LOWER(
                                COALESCE(soh.code, '') ||
                                COALESCE(soh.name, '') ||
                                COALESCE(soh.trans_type, '')
                            ) LIKE CONCAT('%', LOWER(:keyword), '%')
                            OR :keyword = '#'
                        )
                        AND (:customerCode = '#' OR soh.customer_code = :customerCode)
                        AND soh.status = 1
                        AND EXISTS (
                            SELECT 1
                            FROM {h-schema}so_transaction sot
                            WHERE sot.company_id = :cid
                                AND sot.header_id = soh.id
                                AND (
                                    :remainingStock = false
                                    OR (
                                        COALESCE(sot.quantity, 0)
                    
                                        - COALESCE((
                                            SELECT SUM(dot.quantity)
                                            FROM {h-schema}do_transaction dot
                                            JOIN {h-schema}do_header doh ON doh.id = dot.header_id
                                            WHERE doh.status = 5
                                                AND dot.ref_id = sot.id
                                        ), 0)
                    
                                        - COALESCE((
                                            SELECT SUM(ru.quantity)
                                            FROM {h-schema}ref_usage ru
                                            WHERE ru.source_type = 'SO'
                                                AND ru.target_type = 'DO'
                                                AND ru.source_trans_id = sot.id
                                        ), 0)
                                    ) > 0
                                )
                        )
                        AND (
                            soh.requester = :uid
                            OR soh.create_by = :uid
                            OR EXISTS (
                                SELECT 1
                                FROM {h-schema}involve i
                                JOIN {h-schema}so_group sg ON sg.id = i.entity_id
                                WHERE i.company_id = :cid
                                    AND i.entity = 'SoGroup'
                                    AND i.involve_id = :uid
                                    AND i.entity_id = soh.sale_group_id
                                    AND (
                                        i.role = 'admin'
                                        OR (
                                            i.role = 'member'
                                            AND (
                                                (sg.permission = 'READ_ONLY' AND soh.create_by = :uid)
                                                OR (sg.permission = 'READ_GROUP')
                                            )
                                       )
                                    )
                            )
                        )
                    ORDER BY soh.create_date DESC
                    """,
            nativeQuery = true
    )
    Page<SoHeaderProjection> searchForRef(
            @Param("cid") Long cid,
            @Param("uid") String uid,
            @Param("keyword") String keyword,
            @Param("customerCode") String customerCode,
            @Param("remainingStock") boolean remainingStock,
            Pageable pageable
    );

    @Query("""
            SELECT NEW com.xdp.so.dto.SoHeaderDTO(
                soh.id, soh.code, soh.name, soh.type, soh.saleGroupId, soh.saleOrgId,
                soh.salesStyle, soh.transCode, soh.transType, soh.transaction,
                soh.customerCode, soh.documentDate, soh.contractNo, soh.debtLimit, soh.applicablePrice, soh.currency, soh.exchangeType,
                soh.exchangeRateEffectDate, soh.exchangeRate, soh.paymentDeadline, soh.shippingDate, soh.invoiceCancelDate,
                soh.totalAmountBeforeTax, soh.totalAmountAfterTax, soh.requester, soh.orderStatus, soh.responsibleId,
                soh.companyId, soh.createDate, soh.createBy, soh.modifiedDate,
                soh.updateBy, soh.version, soh.status, soh.data, soh.configs, soh.cashflowTypeId, soh.paymentMethod, soh.paymentTermId, soh.referenceDocument, soh.isKeepStock
            )
            FROM SoHeader soh
            WHERE soh.companyId = :cid
                 AND (
                        LOWER(CONCAT(COALESCE(soh.code, ''), COALESCE(soh.name, '')))
                        LIKE CONCAT('%', LOWER(:keyword), '%')
                        OR :keyword = '#'
                      )
                 AND ('#' IN :transCodes OR soh.transCode IN :transCodes)
                 AND (soh.createDate >= COALESCE(:fromDate, soh.createDate))
                 AND (soh.createDate <= COALESCE(:toDate, soh.createDate))
                 AND (soh.shippingDate IS NULL OR soh.shippingDate >= COALESCE(:fromShippingDate, soh.shippingDate))
                 AND (soh.shippingDate IS NULL OR soh.shippingDate <= COALESCE(:toShippingDate, soh.shippingDate))
                 AND (:fromTotalAmount IS NULL OR :fromTotalAmount = -1 OR soh.totalAmountAfterTax >= :fromTotalAmount)
                 AND (:toTotalAmount IS NULL OR :toTotalAmount = -1 OR soh.totalAmountAfterTax <= :toTotalAmount)
                 AND ('#' IN :creators OR soh.createBy IN :creators)
                 AND (-1 IN :statuses OR soh.status IN :statuses)
                 AND (
                    :statusWork = -1
                    OR (:statusWork = 0 AND soh.createBy = :uid)
                    OR (
                        :statusWork IN (1, 2)
                        AND (
                            EXISTS (
                                SELECT 1
                                FROM WorkflowTask wt
                                INNER JOIN WorkflowTaskInvolve wi ON wt.id = wi.taskId
                                WHERE wt.rootId = soh.id
                                    AND wi.involveType = 'user'
                                    AND wi.role = 'responsible'
                                    AND wi.involveId = :uid
                                    AND (
                                        (:statusWork = 1 AND wt.status = 0)
                                        OR (:statusWork = 2 AND wt.status IN (1, 3))
                                  )
                            )
                            OR EXISTS (
                                SELECT 1
                                FROM WorkflowTask wt
                                INNER JOIN WorkflowTaskInvolve wi ON wt.id = wi.taskId
                                INNER JOIN WorkflowGroup wg ON wi.involveId = wg.code AND wg.companyId = :cid
                                WHERE wt.rootId = soh.id
                                    AND wi.involveType = 'group'
                                    AND wi.role = 'responsible'
                                    AND function('array_position', wg.involveIds, :uid) IS NOT NULL
                                    AND (
                                        (:statusWork = 1 AND wt.status = 0)
                                        OR (:statusWork = 2 AND wt.status IN (1, 3))
                                  )
                            )
                        )
                    )
                 )
            ORDER BY soh.createDate DESC
            """)
    Stream<SoHeaderDTO> listWithTask(
            @Param("cid") Long cid,
            @Param("uid") String uid,
            @Param("keyword") String keyword,
            @Param("transCodes") Set<String> transCodes,
            @Param("fromDate") Instant fromDate,
            @Param("toDate") Instant toDate,
            @Param("fromShippingDate") Instant fromShippingDate,
            @Param("toShippingDate") Instant toShippingDate,
            @Param("fromTotalAmount") BigDecimal fromTotalAmount,
            @Param("toTotalAmount") BigDecimal toTotalAmount,
            @Param("creators") Set<String> creators,
            @Param("statuses") Set<Integer> statuses,
            @Param("statusWork") Integer statusWork
    );

    @Query("""
            SELECT NEW com.xdp.so.dto.SoHeaderDTO(
                soh.id, soh.code, soh.name, soh.type, soh.saleGroupId, soh.saleOrgId,
                soh.salesStyle, soh.transCode, soh.transType, soh.transaction,
                soh.customerCode, soh.documentDate, soh.contractNo, soh.debtLimit, soh.applicablePrice, soh.currency, soh.exchangeType,
                soh.exchangeRateEffectDate, soh.exchangeRate, soh.paymentDeadline, soh.shippingDate, soh.invoiceCancelDate,
                soh.totalAmountBeforeTax, soh.totalAmountAfterTax, soh.requester, soh.orderStatus, soh.responsibleId,
                soh.companyId, soh.createDate, soh.createBy, soh.modifiedDate,
                soh.updateBy, soh.version, soh.status, soh.data, soh.configs, soh.cashflowTypeId, soh.paymentMethod, soh.paymentTermId, soh.referenceDocument, soh.isKeepStock
            )
            FROM SoHeader soh
            WHERE soh.companyId = :cid
                 AND (
                        LOWER(CONCAT(COALESCE(soh.code, ''), COALESCE(soh.name, '')))
                        LIKE CONCAT('%', LOWER(:keyword), '%')
                        OR :keyword = '#'
                      )
                 AND ('#' IN :transCodes OR soh.transCode IN :transCodes)
                 AND (soh.createDate >= COALESCE(:fromDate, soh.createDate))
                 AND (soh.createDate <= COALESCE(:toDate, soh.createDate))
                 AND (soh.shippingDate IS NULL OR soh.shippingDate >= COALESCE(:fromShippingDate, soh.shippingDate))
                 AND (soh.shippingDate IS NULL OR soh.shippingDate <= COALESCE(:toShippingDate, soh.shippingDate))
                 AND (:fromTotalAmount IS NULL OR :fromTotalAmount = -1 OR soh.totalAmountAfterTax >= :fromTotalAmount)
                 AND (:toTotalAmount IS NULL OR :toTotalAmount = -1 OR soh.totalAmountAfterTax <= :toTotalAmount)
                 AND ('#' IN :creators OR soh.createBy IN :creators)
                 AND (-1 IN :statuses OR soh.status IN :statuses)
                 AND (
                    (EXISTS (
                        SELECT 1
                        FROM Involve i
                        JOIN SoGroup sg ON sg.id = i.entityId
                        WHERE i.companyId = :cid
                            AND i.entity = 'SoGroup'
                            AND i.involveId = :uid
                            AND i.entityId = soh.saleGroupId
                            AND (
                                i.role = 'admin'
                                OR (
                                    i.role = 'member'
                                    AND (
                                        (sg.permission = 'READ_ONLY' AND soh.createBy = :uid)
                                        OR (sg.permission = 'READ_GROUP')
                                    )
                               )
                            )
                        )
                    )
                    OR (soh.requester = :uid)
                    OR (soh.createBy = :uid)
                    OR (EXISTS (
                         SELECT 1
                         FROM WorkflowTask wt
                         INNER JOIN WorkflowTaskInvolve wi ON wt.id = wi.taskId
                         WHERE wt.rootId = soh.id
                            AND wi.involveType = 'user'
                            AND wi.role = 'responsible'
                            AND wi.involveId = :uid
                    ))
                    OR (EXISTS (
                         SELECT 1
                         FROM WorkflowTask wt
                         INNER JOIN WorkflowTaskInvolve wi ON wt.id = wi.taskId
                         INNER JOIN WorkflowGroup wg ON wi.involveId = wg.code AND wg.companyId = :cid
                         WHERE wt.rootId = soh.id
                            AND wi.involveType = 'group'
                            AND wi.role = 'responsible'
                            AND function('array_position', wg.involveIds, :uid) IS NOT NULL
                    ))
                 )
            ORDER BY soh.createDate DESC
            """)
    Stream<SoHeaderDTO> listAll(
            @Param("cid") Long cid,
            @Param("uid") String uid,
            @Param("keyword") String keyword,
            @Param("transCodes") Set<String> transCodes,
            @Param("fromDate") Instant fromDate,
            @Param("toDate") Instant toDate,
            @Param("fromShippingDate") Instant fromShippingDate,
            @Param("toShippingDate") Instant toShippingDate,
            @Param("fromTotalAmount") BigDecimal fromTotalAmount,
            @Param("toTotalAmount") BigDecimal toTotalAmount,
            @Param("creators") Set<String> creators,
            @Param("statuses") Set<Integer> statuses
    );

    @Query(
            value = """
                    SELECT
                        COUNT(soh.id) AS countAll,
                        SUM(
                            CASE
                                WHEN EXISTS (
                                    SELECT 1
                                    FROM {h-schema}workflow_task wt
                                    INNER JOIN {h-schema}workflow_task_involve wi ON wt.id = wi.task_id
                                    WHERE wt.root_id = soh.id
                                        AND wi.involve_type = 'user'
                                        AND wi.role = 'responsible'
                                        AND wi.involve_id = :uid
                                        AND wt.status IN (0, 1)
                                ) OR EXISTS (
                                    SELECT 1
                                    FROM {h-schema}workflow_task wt
                                    INNER JOIN {h-schema}workflow_task_involve wi ON wt.id = wi.task_id
                                    INNER JOIN {h-schema}workflow_group wg ON wi.involve_id = wg.code AND wg.company_id = :cid
                                    WHERE wt.root_id = soh.id
                                        AND wi.involve_type = 'group'
                                        AND wi.role = 'responsible'
                                        AND array_position(wg.involve_ids, :uid) IS NOT NULL
                                        AND wt.status IN (0, 1)
                                )
                                THEN 1 ELSE 0
                            END
                        ) AS countPending,

                        SUM(
                            CASE
                                WHEN EXISTS (
                                    SELECT 1
                                    FROM {h-schema}workflow_task wt
                                    INNER JOIN {h-schema}workflow_task_involve wi ON wt.id = wi.task_id
                                    WHERE wt.root_id = soh.id
                                        AND wi.involve_type = 'user'
                                        AND wi.role = 'responsible'
                                        AND wi.involve_id = :uid
                                        AND wt.status IN (2, 3)
                                ) OR EXISTS (
                                    SELECT 1
                                    FROM {h-schema}workflow_task wt
                                    INNER JOIN {h-schema}workflow_task_involve wi ON wt.id = wi.task_id
                                    INNER JOIN {h-schema}workflow_group wg ON wi.involve_id = wg.code AND wg.company_id = :cid
                                    WHERE wt.root_id = soh.id
                                        AND wi.involve_type = 'group'
                                        AND wi.role = 'responsible'
                                        AND array_position(wg.involve_ids, :uid) IS NOT NULL
                                        AND wt.status IN (2, 3)
                                )
                                THEN 1 ELSE 0
                            END
                        ) AS countApproved,
                    
                        SUM(
                            CASE
                                WHEN soh.create_by = :uid THEN 1 ELSE 0
                            END
                        ) AS countRequest
                    
                    FROM {h-schema}so_header soh
                    WHERE soh.company_id = :cid
                    AND (
                        (EXISTS (
                            SELECT 1
                            FROM {h-schema}involve i
                            JOIN {h-schema}so_group sg ON sg.id = i.entity_id
                            WHERE i.company_id = :cid
                                AND i.entity = 'SoGroup'
                                AND i.involve_id = :uid
                                AND i.entity_id = soh.sale_group_id
                                AND (
                                    i.role = 'admin'
                                    OR (
                                        i.role = 'member'
                                        AND (
                                            (sg.permission = 'READ_ONLY' AND soh.create_by = :uid)
                                            OR (sg.permission = 'READ_GROUP')
                                        )
                                   )
                                )
                           )
                       )
                       OR (soh.requester = :uid)
                       OR (soh.create_by = :uid)
                       OR EXISTS (
                            SELECT 1
                            FROM {h-schema}workflow_task wt
                            INNER JOIN {h-schema}workflow_task_involve wi ON wt.id = wi.task_id
                            WHERE wt.root_id = soh.id
                                AND wi.involve_type = 'user'
                                AND wi.role = 'responsible'
                                AND wi.involve_id = :uid
                       )
                       OR EXISTS (
                            SELECT 1
                            FROM {h-schema}workflow_task wt
                            INNER JOIN {h-schema}workflow_task_involve wi ON wt.id = wi.task_id
                            INNER JOIN {h-schema}workflow_group wg ON wi.involve_id = wg.code AND wg.company_id = :cid
                            WHERE wt.root_id = soh.id
                                AND wi.involve_type = 'group'
                                AND wi.role = 'responsible'
                                AND array_position(wg.involve_ids, :uid) IS NOT NULL
                       )
                    )
                    """,
            nativeQuery = true
    )
    TaskCountResponse countTaskSummary(
            @Param("cid") Long cid,
            @Param("uid") String uid
    );

    Optional<SoHeader> findByCompanyIdAndCode(Long cid, String code);

    Optional<SoHeader> findByCompanyIdAndId(Long cid, Long id);

    Stream<SoHeader> findByCompanyIdAndIdIn(Long cid, Set<Long> ids);

    @Query("""
            SELECT NEW com.xdp.so.dto.SoHeaderDTO(
                soh.id, soh.code, soh.name, soh.type, soh.saleGroupId, soh.saleOrgId,
                soh.salesStyle, soh.transCode, soh.transType, soh.transaction,
                soh.customerCode, soh.documentDate, soh.contractNo, soh.debtLimit, soh.applicablePrice, soh.currency, soh.exchangeType,
                soh.exchangeRateEffectDate, soh.exchangeRate, soh.paymentDeadline, soh.shippingDate, soh.invoiceCancelDate,
                soh.totalAmountBeforeTax, soh.totalAmountAfterTax, soh.requester, soh.orderStatus, soh.responsibleId,
                soh.companyId, soh.createDate, soh.createBy, soh.modifiedDate,
                soh.updateBy, soh.version, soh.status, soh.data, soh.configs, soh.cashflowTypeId, soh.paymentMethod, soh.paymentTermId, soh.referenceDocument, soh.isKeepStock
            )
            FROM SoHeader soh
            WHERE soh.companyId = :cid
              AND (
                    LOWER(CONCAT(COALESCE(soh.code, ''), COALESCE(soh.name, '')))
                    LIKE CONCAT('%', LOWER(:keyword), '%')
                    OR :keyword = '#'
                  )
              AND (-1 = :status OR soh.status = :status)
            """)
    Stream<SoHeaderDTO> getList(
            @Param("cid") Long cid,
            @Param("keyword") String keyword,
            @Param("status") Integer status
    );

    @Query("""
            SELECT NEW com.xdp.so.dto.SoHeaderDTO(
                soh.id, soh.code, soh.name, soh.type, soh.saleGroupId, soh.saleOrgId,
                soh.salesStyle, soh.transCode, soh.transType, soh.transaction,
                soh.customerCode, soh.documentDate, soh.contractNo, soh.debtLimit, soh.applicablePrice, soh.currency, soh.exchangeType,
                soh.exchangeRateEffectDate, soh.exchangeRate, soh.paymentDeadline, soh.shippingDate, soh.invoiceCancelDate,
                soh.totalAmountBeforeTax, soh.totalAmountAfterTax, soh.requester, soh.orderStatus, soh.responsibleId,
                soh.companyId, soh.createDate, soh.createBy, soh.modifiedDate,
                soh.updateBy, soh.version, soh.status, soh.data, soh.configs, soh.cashflowTypeId, soh.paymentMethod, soh.paymentTermId, soh.referenceDocument, soh.isKeepStock
            )
            FROM SoHeader soh
            WHERE soh.companyId = :cid
                AND (soh.code IN :codes)
            """)
    Stream<SoHeaderDTO> getByCodes(
            @Param("cid") Long cid,
            @Param("codes") Set<String> codes
    );

    @Query("""
            SELECT NEW com.xdp.so.dto.SoHeaderDTO(
                soh.id, soh.code, soh.name, soh.type, soh.saleGroupId, soh.saleOrgId,
                soh.salesStyle, soh.transCode, soh.transType, soh.transaction,
                soh.customerCode, soh.documentDate, soh.contractNo, soh.debtLimit, soh.applicablePrice, soh.currency, soh.exchangeType,
                soh.exchangeRateEffectDate, soh.exchangeRate, soh.paymentDeadline, soh.shippingDate, soh.invoiceCancelDate,
                soh.totalAmountBeforeTax, soh.totalAmountAfterTax, soh.requester, soh.orderStatus, soh.responsibleId,
                soh.companyId, soh.createDate, soh.createBy, soh.modifiedDate,
                soh.updateBy, soh.version, soh.status, soh.data, soh.configs, soh.cashflowTypeId, soh.paymentMethod, soh.paymentTermId, soh.referenceDocument, soh.isKeepStock
            )
            FROM SoHeader soh
            WHERE soh.companyId = :cid
                AND (soh.id = :id)
            """)
    Optional<SoHeaderDTO> getById(Long cid, Long id);

    @Query("""
            SELECT NEW com.xdp.so.dto.SoHeaderDTO(
                soh.id, soh.code, soh.name, soh.type, soh.saleGroupId, soh.saleOrgId,
                soh.salesStyle, soh.transCode, soh.transType, soh.transaction,
                soh.customerCode, soh.documentDate, soh.contractNo, soh.debtLimit, soh.applicablePrice, soh.currency, soh.exchangeType,
                soh.exchangeRateEffectDate, soh.exchangeRate, soh.paymentDeadline, soh.shippingDate, soh.invoiceCancelDate,
                soh.totalAmountBeforeTax, soh.totalAmountAfterTax, soh.requester, soh.orderStatus, soh.responsibleId,
                soh.companyId, soh.createDate, soh.createBy, soh.modifiedDate,
                soh.updateBy, soh.version, soh.status, soh.data, soh.configs, soh.cashflowTypeId, soh.paymentMethod, soh.paymentTermId, soh.referenceDocument, soh.isKeepStock
            )
            FROM SoHeader soh
            WHERE soh.companyId = :cid
                AND (soh.code = :code)
            """)
    Optional<SoHeaderDTO> getByCode(Long cid, String code);

    @Query("""
            SELECT NEW com.xdp.so.dto.SoHeaderDTO(
                soh.id, soh.code, soh.name, soh.type, soh.saleGroupId, soh.saleOrgId,
                soh.salesStyle, soh.transCode, soh.transType, soh.transaction,
                soh.customerCode, soh.documentDate, soh.contractNo, soh.debtLimit, soh.applicablePrice, soh.currency, soh.exchangeType,
                soh.exchangeRateEffectDate, soh.exchangeRate, soh.paymentDeadline, soh.shippingDate, soh.invoiceCancelDate,
                soh.totalAmountBeforeTax, soh.totalAmountAfterTax, soh.requester, soh.orderStatus, soh.responsibleId,
                soh.companyId, soh.createDate, soh.createBy, soh.modifiedDate,
                soh.updateBy, soh.version, soh.status, soh.data, soh.configs, soh.cashflowTypeId, soh.paymentMethod, soh.paymentTermId, soh.referenceDocument, soh.isKeepStock
            )
            FROM SoHeader soh
            WHERE soh.companyId = :cid
              AND soh.id IN (:ids)
            """)
    Stream<SoHeaderDTO> getByIds(
            @Param("cid") Long cid,
            @Param("ids") Set<Long> ids
    );

    @Query("""
            SELECT NEW com.xdp.so.dto.SoHeaderDTO(
                soh.id, soh.code, soh.name, soh.type, soh.saleGroupId, soh.saleOrgId,
                soh.salesStyle, soh.transCode, soh.transType, soh.transaction,
                soh.customerCode, soh.documentDate, soh.contractNo, soh.debtLimit, soh.applicablePrice, soh.currency, soh.exchangeType,
                soh.exchangeRateEffectDate, soh.exchangeRate, soh.paymentDeadline, soh.shippingDate, soh.invoiceCancelDate,
                soh.totalAmountBeforeTax, soh.totalAmountAfterTax, soh.requester, soh.orderStatus, soh.responsibleId,
                soh.companyId, soh.createDate, soh.createBy, soh.modifiedDate,
                soh.updateBy, soh.version, soh.status, soh.data, soh.configs, soh.cashflowTypeId, soh.paymentMethod, soh.paymentTermId, soh.referenceDocument, soh.isKeepStock
            )
            FROM SoHeader soh
            WHERE soh.companyId = :cid
              AND soh.id IN (:ids)
              AND soh.status = :status
            """)
    Stream<SoHeaderDTO> getByIds(
            @Param("cid") Long cid,
            @Param("ids") Set<Long> ids,
            @Param("status") Integer status
    );

    @Query("""
            SELECT NEW com.xdp.so.dto.SoHeaderDTO(
                soh.id, soh.code, soh.name, soh.type, soh.transaction, soh.customerCode,
                soh.documentDate, soh.contractNo, soh.currency, soh.shippingDate, soh.requester, soh.status
            )
            FROM SoHeader soh
            WHERE soh.companyId = :cid
              AND soh.id IN (:ids)
              AND soh.status = :status
            """)
    Stream<SoHeaderDTO> getByIdsForProd(
            @Param("cid") Long cid,
            @Param("ids") Set<Long> ids,
            @Param("status") Integer status
    );

    @Transactional
    @Modifying
    @Query(value = """
            WITH transaction_summary AS (
                SELECT
                    header_id,
                    COALESCE(SUM(total_amount_before_tax), 0) AS sum_total_amount
                FROM {h-schema}so_transaction
                WHERE company_id = :cid
                  AND header_id IN (:headerIds)
                GROUP BY header_id
            )
            UPDATE {h-schema}so_header h
            SET total_amount_before_tax = t.sum_total_amount
            FROM transaction_summary t
            WHERE h.company_id = :cid
              AND h.id = t.header_id
            """, nativeQuery = true)
    void updateTotalAmountBeforeTax(@Param("cid") Long cid,
                                    @Param("headerIds") Set<Long> headerIds);

    @Transactional
    @Modifying
    @Query(value = """
            WITH transaction_summary AS (
                SELECT
                    header_id,
                    COALESCE(SUM(total_amount_after_tax), 0) AS sum_total_amount
                FROM {h-schema}so_transaction
                WHERE company_id = :cid
                  AND header_id IN (:headerIds)
                GROUP BY header_id
            )
            UPDATE {h-schema}so_header h
            SET total_amount_after_tax = t.sum_total_amount
            FROM transaction_summary t
            WHERE h.company_id = :cid
              AND h.id = t.header_id
            """, nativeQuery = true)
    void updateTotalAmountAfterTax(@Param("cid") Long cid,
                                   @Param("headerIds") Set<Long> headerIds);
    @Query("""
        SELECT NEW com.xdp.so.dto.SoHeaderDTO(
            soh.id, soh.code, soh.name, soh.type, soh.saleGroupId, soh.saleOrgId,
            soh.salesStyle, soh.transCode, soh.transType, soh.transaction,
            soh.customerCode, soh.documentDate, soh.contractNo, soh.debtLimit, soh.applicablePrice, soh.currency, soh.exchangeType,
            soh.exchangeRateEffectDate, soh.exchangeRate, soh.paymentDeadline, soh.shippingDate, soh.invoiceCancelDate,
            soh.totalAmountBeforeTax, soh.totalAmountAfterTax, soh.requester, soh.orderStatus, soh.responsibleId,
            soh.companyId, soh.createDate, soh.createBy, soh.modifiedDate,
            soh.updateBy, soh.version, soh.status, soh.data, soh.configs, soh.cashflowTypeId, soh.paymentMethod, soh.paymentTermId, soh.referenceDocument, soh.isKeepStock
        )
        FROM SoHeader soh
        WHERE soh.companyId = :cid
                 AND (
                        LOWER(CONCAT(COALESCE(soh.code, ''), COALESCE(soh.name, '')))
                        LIKE CONCAT('%', LOWER(:keyword), '%')
                        OR :keyword = '#'
                      )
                 AND (soh.createDate >= COALESCE(:fromDate, soh.createDate))
                 AND (soh.createDate <= COALESCE(:toDate, soh.createDate))
                 AND (soh.shippingDate IS NULL OR soh.shippingDate >= COALESCE(:fromShippingDate, soh.shippingDate))
                 AND (soh.shippingDate IS NULL OR soh.shippingDate <= COALESCE(:toShippingDate, soh.shippingDate))
             AND (-1 IN :statuses OR soh.status IN :statuses)
             ORDER BY soh.createDate DESC
        """)
    List<SoHeaderDTO> searchAll(
            @Param("cid") Long cid,
            @Param("keyword") String keyword,
            @Param("fromDate") Instant fromDate,
            @Param("toDate") Instant toDate,
            @Param("fromShippingDate") Instant fromShippingDate,
            @Param("toShippingDate") Instant toShippingDate,
            @Param("statuses") Set<Integer> statuses
    );

    @Query("""
        SELECT NEW com.xdp.so.dto.SoHeaderDTO(
            soh.id, soh.code, soh.name, soh.type, soh.saleGroupId, soh.saleOrgId,
            soh.salesStyle, soh.transCode, soh.transType, soh.transaction,
            soh.customerCode, soh.documentDate, soh.contractNo, soh.debtLimit, soh.applicablePrice, soh.currency, soh.exchangeType,
            soh.exchangeRateEffectDate, soh.exchangeRate, soh.paymentDeadline, soh.shippingDate, soh.invoiceCancelDate,
            soh.totalAmountBeforeTax, soh.totalAmountAfterTax, soh.requester, soh.orderStatus, soh.responsibleId,
            soh.companyId, soh.createDate, soh.createBy, soh.modifiedDate,
            soh.updateBy, soh.version, soh.status, soh.data, soh.configs, soh.cashflowTypeId, soh.paymentMethod, soh.paymentTermId, soh.referenceDocument, soh.isKeepStock
        )
        FROM SoHeader soh
        WHERE soh.companyId = :cid
                 AND (
                        LOWER(CONCAT(COALESCE(soh.code, ''), COALESCE(soh.name, '')))
                        LIKE CONCAT('%', LOWER(:keyword), '%')
                        OR :keyword = '#'
                      )
                 AND (soh.createDate >= COALESCE(:fromDate, soh.createDate))
                 AND (soh.createDate <= COALESCE(:toDate, soh.createDate))
                 AND (soh.shippingDate IS NULL OR soh.shippingDate >= COALESCE(:fromShippingDate, soh.shippingDate))
                 AND (soh.shippingDate IS NULL OR soh.shippingDate <= COALESCE(:toShippingDate, soh.shippingDate))
             AND (-1 IN :statuses OR soh.status IN :statuses)
             ORDER BY soh.createDate DESC
        """)
    Page<SoHeaderDTO> searchPageAll(
            @Param("cid") Long cid,
            @Param("keyword") String keyword,
            @Param("fromDate") Instant fromDate,
            @Param("toDate") Instant toDate,
            @Param("fromShippingDate") Instant fromShippingDate,
            @Param("toShippingDate") Instant toShippingDate,
            @Param("statuses") Set<Integer> statuses,
            Pageable pageable
    );

    /**
     * FR-013 OD-003: Tổng total_amount_after_tax của SO pending cho 1 KH.
     * Dùng để bổ sung vào usedCredit của CRM (CRM chỉ tính SO approved).
     * Phase 2 simplification: chỉ tính SO pending cùng currency với creditCurrency
     * (không quy đổi tỷ giá cho pendingTotal).
     * Lọc theo customer_code (String) thay vì customer_id: customer_id hiện chưa được
     * ghi ổn định xuống DB qua raw JDBC batch saver (SoHeaderCustomRepo), trong khi
     * customer_code luôn được lưu đúng — nên dùng customer_code làm khóa match ở đây.
     * excludeId: dùng khi update SO — loại chính SO đang sửa ra khỏi tổng pending
     * (nó vẫn đang ở status PENDING nhưng không nên tự trừ vào hạn mức của chính nó).
     */
    @Query(value = """
            SELECT COALESCE(SUM(h.total_amount_after_tax), 0)
            FROM {h-schema}so_header h
            WHERE h.company_id = :cid
              AND h.customer_code = :customerCode
              AND h.status = :status
              AND h.currency = :currency
              AND (CAST(:excludeId AS BIGINT) IS NULL OR h.id != CAST(:excludeId AS BIGINT))
            """, nativeQuery = true)
    BigDecimal sumPendingTotalByCustomer(
            @Param("cid") Long cid,
            @Param("customerCode") String customerCode,
            @Param("status") Integer status,
            @Param("currency") String currency,
            @Param("excludeId") Long excludeId);

    @Query("""
        SELECT s FROM SoHeader s
        WHERE s.companyId = :cid
          AND (COALESCE(:keyword, '#') = '#'
               OR LOWER(s.code) LIKE LOWER(CONCAT('%', :keyword, '%'))
               OR LOWER(COALESCE(s.name, '')) LIKE LOWER(CONCAT('%', :keyword, '%')))
        ORDER BY s.createDate DESC
        """)
    List<SoHeader> findAllForJobfile(
            @Param("cid") Long cid,
            @Param("keyword") String keyword
    );
}
