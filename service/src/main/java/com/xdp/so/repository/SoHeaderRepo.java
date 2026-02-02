package com.xdp.so.repository;

import com.xdp.lib.repo.BaseRepo;
import com.xdp.so.dto.SoHeaderDTO;
import com.xdp.so.dto.projection.SoHeaderProjection;
import com.xdp.so.dto.projection.TaskCountResponse;
import com.xdp.so.model.SoHeader;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.Date;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

@Repository
public interface SoHeaderRepo extends BaseRepo<SoHeader, Long> {

    @Query("""
            SELECT NEW com.xdp.so.dto.SoHeaderDTO(
                soh.id, soh.code, soh.name, soh.type, soh.saleGroupId, soh.saleOrgId,
                soh.salesStyle, soh.transCode, soh.transType, soh.transaction,
                soh.customerCode, soh.contractNo, soh.debtLimit, soh.applicablePrice, soh.currency, soh.exchangeType,
                soh.exchangeRateEffectDate, soh.exchangeRate, soh.paymentDeadline, soh.shippingDate, soh.invoiceCancelDate,
                soh.totalOrderAmount, soh.totalDiscountValue, soh.totalAmount, soh.requester, soh.orderStatus,
                soh.responsibleId, soh.processInstanceId, soh.state,
                soh.companyId, soh.createDate, soh.createBy, soh.modifiedDate,
                soh.updateBy, soh.version, soh.status, soh.data, soh.configs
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
                 AND (soh.shippingDate >= COALESCE(:fromShippingDate, soh.shippingDate))
                 AND (soh.shippingDate <= COALESCE(:toShippingDate, soh.shippingDate))
                 AND (:fromTotalAmount IS NULL OR :fromTotalAmount = -1 OR soh.totalAmount >= :fromTotalAmount)
                 AND (:toTotalAmount IS NULL OR :toTotalAmount = -1 OR soh.totalAmount <= :toTotalAmount)
                 AND ('#' IN :creators OR soh.createBy IN :creators)
                 AND (-1 IN :statuses OR soh.status IN :statuses)
                 AND (
                    (:statusWork = 0 AND soh.createBy = :uid)
                    OR (
                        :statusWork IN (1, 2)
                        AND EXISTS (
                            SELECT 1
                            FROM WorkflowActivity wa
                            JOIN WorkflowTask wt ON wt.workflowActivityId = wa.id
                            WHERE wa.companyId = :cid
                                AND wa.workflowProcessInstanceId = soh.processInstanceId
                                AND wt.responsibleId = :uid
                                AND (
                                    (:statusWork = 1 AND wt.status = 0)
                                    OR (:statusWork = 2 AND wt.status IN (1, 3))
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
            @Param("fromDate") Date fromDate,
            @Param("toDate") Date toDate,
            @Param("fromShippingDate") Date fromShippingDate,
            @Param("toShippingDate") Date toShippingDate,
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
                soh.customerCode, soh.contractNo, soh.debtLimit, soh.applicablePrice, soh.currency, soh.exchangeType,
                soh.exchangeRateEffectDate, soh.exchangeRate, soh.paymentDeadline, soh.shippingDate, soh.invoiceCancelDate,
                soh.totalOrderAmount, soh.totalDiscountValue, soh.totalAmount, soh.requester, soh.orderStatus,
                soh.responsibleId, soh.processInstanceId, soh.state,
                soh.companyId, soh.createDate, soh.createBy, soh.modifiedDate,
                soh.updateBy, soh.version, soh.status, soh.data, soh.configs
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
                 AND (soh.shippingDate >= COALESCE(:fromShippingDate, soh.shippingDate))
                 AND (soh.shippingDate <= COALESCE(:toShippingDate, soh.shippingDate))
                 AND (:fromTotalAmount IS NULL OR :fromTotalAmount = -1 OR soh.totalAmount >= :fromTotalAmount)
                 AND (:toTotalAmount IS NULL OR :toTotalAmount = -1 OR soh.totalAmount <= :toTotalAmount)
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
                            FROM WorkflowActivity wa
                            JOIN WorkflowTask wt ON wt.workflowActivityId = wa.id
                            WHERE wa.companyId = :cid
                                AND wa.workflowProcessInstanceId = soh.processInstanceId
                                AND wt.responsibleId = :uid
                            )
                    )
                 )
            ORDER BY soh.createDate DESC
            """)
    Page<SoHeaderDTO> searchAll(
            @Param("cid") Long cid,
            @Param("uid") String uid,
            @Param("keyword") String keyword,
            @Param("transCodes") Set<String> transCodes,
            @Param("fromDate") Date fromDate,
            @Param("toDate") Date toDate,
            @Param("fromShippingDate") Date fromShippingDate,
            @Param("toShippingDate") Date toShippingDate,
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
                        soh.total_order_amount,
                        soh.total_discount_value,
                        soh.total_amount,
                        soh.requester,
                        soh.order_status,
                        soh.responsible_id,
                        soh.process_instance_id,
                        soh.state,
                        soh.company_id,
                        soh.create_date,
                        soh.create_by,
                        soh.modified_date,
                        soh.update_by,
                        soh.version,
                        soh.status
                    FROM scm_so_service.so_header soh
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
                            FROM scm_so_service.so_transaction sot
                            LEFT JOIN (
                                SELECT
                                    ru.source_trans_id AS sid,
                                    SUM(ru.quantity) AS total_qty
                                FROM scm_so_service.ref_usage ru
                                WHERE ru.source_type = 'SO'
                                  AND ru.target_type = 'DO'
                                GROUP BY ru.source_trans_id
                            ) so_usage_sum
                                ON so_usage_sum.sid = sot.id
                            WHERE sot.company_id = :cid
                              AND sot.header_id = soh.id
                              AND (:siteId = -1 OR sot.site_id = :siteId)
                              AND (
                                    :remainingStock = false
                                    OR (sot.quantity - COALESCE(so_usage_sum.total_qty, 0) > 0)
                              )
                      )
                      AND EXISTS (
                            SELECT 1
                            FROM scm_so_service.involve i
                            JOIN scm_so_service.so_group sg ON sg.id = i.entity_id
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
                    ORDER BY soh.create_date DESC
                    """,
            nativeQuery = true
    )
    Page<SoHeaderProjection> searchForRef(
            @Param("cid") Long cid,
            @Param("uid") String uid,
            @Param("keyword") String keyword,
            @Param("siteId") Long siteId,
            @Param("customerCode") String customerCode,
            @Param("remainingStock") boolean remainingStock,
            Pageable pageable
    );

    @Query("""
            SELECT NEW com.xdp.so.dto.SoHeaderDTO(
                soh.id, soh.code, soh.name, soh.type, soh.saleGroupId, soh.saleOrgId,
                soh.salesStyle, soh.transCode, soh.transType, soh.transaction,
                soh.customerCode, soh.contractNo, soh.debtLimit, soh.applicablePrice, soh.currency, soh.exchangeType,
                soh.exchangeRateEffectDate, soh.exchangeRate, soh.paymentDeadline, soh.shippingDate, soh.invoiceCancelDate,
                soh.totalOrderAmount, soh.totalDiscountValue, soh.totalAmount, soh.requester, soh.orderStatus,
                soh.responsibleId, soh.processInstanceId, soh.state,
                soh.companyId, soh.createDate, soh.createBy, soh.modifiedDate,
                soh.updateBy, soh.version, soh.status, soh.data, soh.configs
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
                 AND (soh.shippingDate >= COALESCE(:fromShippingDate, soh.shippingDate))
                 AND (soh.shippingDate <= COALESCE(:toShippingDate, soh.shippingDate))
                 AND (:fromTotalAmount IS NULL OR :fromTotalAmount = -1 OR soh.totalAmount >= :fromTotalAmount)
                 AND (:toTotalAmount IS NULL OR :toTotalAmount = -1 OR soh.totalAmount <= :toTotalAmount)
                 AND ('#' IN :creators OR soh.createBy IN :creators)
                 AND (-1 IN :statuses OR soh.status IN :statuses)
                 AND (
                    (:statusWork = 0 AND soh.createBy = :uid)
                    OR (
                        :statusWork IN (1, 2)
                        AND EXISTS (
                            SELECT 1
                            FROM WorkflowActivity wa
                            JOIN WorkflowTask wt ON wt.workflowActivityId = wa.id
                            WHERE wa.companyId = :cid
                                AND wa.workflowProcessInstanceId = soh.processInstanceId
                                AND wt.responsibleId = :uid
                                AND (
                                    (:statusWork = 1 AND wt.status = 0)
                                    OR (:statusWork = 2 AND wt.status IN (1, 3))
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
            @Param("fromDate") Date fromDate,
            @Param("toDate") Date toDate,
            @Param("fromShippingDate") Date fromShippingDate,
            @Param("toShippingDate") Date toShippingDate,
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
                soh.customerCode, soh.contractNo, soh.debtLimit, soh.applicablePrice, soh.currency, soh.exchangeType,
                soh.exchangeRateEffectDate, soh.exchangeRate, soh.paymentDeadline, soh.shippingDate, soh.invoiceCancelDate,
                soh.totalOrderAmount, soh.totalDiscountValue, soh.totalAmount, soh.requester, soh.orderStatus,
                soh.responsibleId, soh.processInstanceId, soh.state,
                soh.companyId, soh.createDate, soh.createBy, soh.modifiedDate,
                soh.updateBy, soh.version, soh.status, soh.data, soh.configs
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
                 AND (soh.shippingDate >= COALESCE(:fromShippingDate, soh.shippingDate))
                 AND (soh.shippingDate <= COALESCE(:toShippingDate, soh.shippingDate))
                 AND (:fromTotalAmount IS NULL OR :fromTotalAmount = -1 OR soh.totalAmount >= :fromTotalAmount)
                 AND (:toTotalAmount IS NULL OR :toTotalAmount = -1 OR soh.totalAmount <= :toTotalAmount)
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
                            FROM WorkflowActivity wa
                            JOIN WorkflowTask wt ON wt.workflowActivityId = wa.id
                            WHERE wa.companyId = :cid
                                AND wa.workflowProcessInstanceId = soh.processInstanceId
                                AND wt.responsibleId = :uid
                            )
                    )
                 )
            ORDER BY soh.createDate DESC
            """)
    Stream<SoHeaderDTO> listAll(
            @Param("cid") Long cid,
            @Param("uid") String uid,
            @Param("keyword") String keyword,
            @Param("transCodes") Set<String> transCodes,
            @Param("fromDate") Date fromDate,
            @Param("toDate") Date toDate,
            @Param("fromShippingDate") Date fromShippingDate,
            @Param("toShippingDate") Date toShippingDate,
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
                                    FROM scm_so_service.workflow_activity wa
                                    JOIN scm_so_service.workflow_task wt
                                      ON wt.workflow_activity_id = wa.id
                                    WHERE wa.company_id = :cid
                                      AND wa.workflow_process_instance_id = soh.process_instance_id
                                      AND wt.responsible_id = :uid
                                      AND wt.status = 0
                                )
                                THEN 1 ELSE 0
                            END
                        ) AS countPending,

                        SUM(
                            CASE
                                WHEN EXISTS (
                                    SELECT 1
                                    FROM scm_so_service.workflow_activity wa
                                    JOIN scm_so_service.workflow_task wt
                                      ON wt.workflow_activity_id = wa.id
                                    WHERE wa.company_id = :cid
                                      AND wa.workflow_process_instance_id = soh.process_instance_id
                                      AND wt.responsible_id = :uid
                                      AND wt.status IN (1, 3)
                                )
                                THEN 1 ELSE 0
                            END
                        ) AS countApproved,

                        SUM(
                            CASE
                                WHEN soh.create_by = :uid THEN 1 ELSE 0
                            END
                        ) AS countRequest

                    FROM scm_so_service.so_header soh
                    WHERE soh.company_id = :cid
                    AND (
                        (EXISTS (
                            SELECT 1
                            FROM scm_so_service.involve i
                            JOIN scm_so_service.so_group sg ON sg.id = i.entity_id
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
                       OR (EXISTS (
                               SELECT 1
                               FROM scm_so_service.workflow_activity wa
                               JOIN scm_so_service.workflow_task wt ON wt.workflow_activity_id = wa.id
                               WHERE wa.company_id = :cid
                                   AND wa.workflow_process_instance_id = soh.process_instance_id
                                   AND wt.responsible_id = :uid
                               )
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
                soh.customerCode, soh.contractNo, soh.debtLimit, soh.applicablePrice, soh.currency, soh.exchangeType,
                soh.exchangeRateEffectDate, soh.exchangeRate, soh.paymentDeadline, soh.shippingDate, soh.invoiceCancelDate,
                soh.totalOrderAmount, soh.totalDiscountValue, soh.totalAmount, soh.requester, soh.orderStatus,
                soh.responsibleId, soh.processInstanceId, soh.state,
                soh.companyId, soh.createDate, soh.createBy, soh.modifiedDate,
                soh.updateBy, soh.version, soh.status, soh.data, soh.configs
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
                soh.customerCode, soh.contractNo, soh.debtLimit, soh.applicablePrice, soh.currency, soh.exchangeType,
                soh.exchangeRateEffectDate, soh.exchangeRate, soh.paymentDeadline, soh.shippingDate, soh.invoiceCancelDate,
                soh.totalOrderAmount, soh.totalDiscountValue, soh.totalAmount, soh.requester, soh.orderStatus,
                soh.responsibleId, soh.processInstanceId, soh.state,
                soh.companyId, soh.createDate, soh.createBy, soh.modifiedDate,
                soh.updateBy, soh.version, soh.status, soh.data, soh.configs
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
                soh.customerCode, soh.contractNo, soh.debtLimit, soh.applicablePrice, soh.currency, soh.exchangeType,
                soh.exchangeRateEffectDate, soh.exchangeRate, soh.paymentDeadline, soh.shippingDate, soh.invoiceCancelDate,
                soh.totalOrderAmount, soh.totalDiscountValue, soh.totalAmount, soh.requester, soh.orderStatus,
                soh.responsibleId, soh.processInstanceId, soh.state,
                soh.companyId, soh.createDate, soh.createBy, soh.modifiedDate,
                soh.updateBy, soh.version, soh.status, soh.data, soh.configs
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
                soh.customerCode, soh.contractNo, soh.debtLimit, soh.applicablePrice, soh.currency, soh.exchangeType,
                soh.exchangeRateEffectDate, soh.exchangeRate, soh.paymentDeadline, soh.shippingDate, soh.invoiceCancelDate,
                soh.totalOrderAmount, soh.totalDiscountValue, soh.totalAmount, soh.requester, soh.orderStatus,
                soh.responsibleId, soh.processInstanceId, soh.state,
                soh.companyId, soh.createDate, soh.createBy, soh.modifiedDate,
                soh.updateBy, soh.version, soh.status, soh.data, soh.configs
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
                soh.customerCode, soh.contractNo, soh.debtLimit, soh.applicablePrice, soh.currency, soh.exchangeType,
                soh.exchangeRateEffectDate, soh.exchangeRate, soh.paymentDeadline, soh.shippingDate, soh.invoiceCancelDate,
                soh.totalOrderAmount, soh.totalDiscountValue, soh.totalAmount, soh.requester, soh.orderStatus,
                soh.responsibleId, soh.processInstanceId, soh.state,
                soh.companyId, soh.createDate, soh.createBy, soh.modifiedDate,
                soh.updateBy, soh.version, soh.status, soh.data, soh.configs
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
                soh.customerCode, soh.contractNo, soh.debtLimit, soh.applicablePrice, soh.currency, soh.exchangeType,
                soh.exchangeRateEffectDate, soh.exchangeRate, soh.paymentDeadline, soh.shippingDate, soh.invoiceCancelDate,
                soh.totalOrderAmount, soh.totalDiscountValue, soh.totalAmount, soh.requester, soh.orderStatus,
                soh.responsibleId, soh.processInstanceId, soh.state,
                soh.companyId, soh.createDate, soh.createBy, soh.modifiedDate,
                soh.updateBy, soh.version, soh.status, soh.data, soh.configs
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
                soh.id, soh.code, soh.name, soh.transaction, soh.customerCode,
                soh.contractNo, soh.currency, soh.shippingDate, soh.requester, soh.status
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

    @Query("""
            SELECT soh
            FROM SoHeader soh
            WHERE soh.companyId = :cid
              AND (soh.processInstanceId = :processInstanceId
                   OR (:processInstanceId = 0L AND soh.id = :id))
              AND (soh.id = :id
                   OR (:id = 0 AND soh.processInstanceId = :processInstanceId))
            """)
    Optional<SoHeader> findByCompanyIdAndIdOrProcessInstanceId(Long cid, Long id, Long processInstanceId);

}
