package com.xdp.so.repository;

import com.xdp.lib.repo.BaseRepo;
import com.xdp.so.dto.SoHeaderDTO;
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
                soh.id, soh.code, soh.name, soh.type, soh.salesStyle, soh.transCode, soh.transType, soh.transaction,
                soh.customerCode, soh.contractNo, soh.debtLimit, soh.applicablePrice, soh.currency, soh.exchangeType,
                soh.exchangeRateEffectDate, soh.exchangeRate, soh.paymentDeadline, soh.shippingDate, soh.invoiceCancelDate,
                soh.totalOrderAmount, soh.totalDiscountValue, soh.totalAmount, soh.requester, soh.orderStatus,
                soh.responsibleId, soh.processInstanceId, soh.state,
                soh.companyId, soh.createDate, soh.createBy, soh.modifiedDate,
                soh.updateBy, soh.version, soh.status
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
                    :statusWork = -1
                    OR (:statusWork = 0 AND soh.createBy = :uid)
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
    Page<SoHeaderDTO> search(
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

    @Query(
            value = """
                    SELECT DISTINCT NEW com.xdp.so.dto.SoHeaderDTO(
                        soh.id, soh.code, soh.name, soh.type, soh.salesStyle, soh.transCode, soh.transType, soh.transaction,
                        soh.customerCode, soh.contractNo, soh.debtLimit, soh.applicablePrice, soh.currency, soh.exchangeType,
                        soh.exchangeRateEffectDate, soh.exchangeRate, soh.paymentDeadline, soh.shippingDate, soh.invoiceCancelDate,
                        soh.totalOrderAmount, soh.totalDiscountValue, soh.totalAmount, soh.requester, soh.orderStatus,
                        soh.responsibleId, soh.processInstanceId, soh.state,
                        soh.companyId, soh.createDate, soh.createBy, soh.modifiedDate,
                        soh.updateBy, soh.version, soh.status
                    )
                    FROM SoHeader soh
                    JOIN SoTransaction sot ON sot.headerId = soh.id
                    LEFT JOIN (
                        SELECT ru.sourceTransId AS sid, SUM(ru.quantity) AS totalQty
                        FROM RefUsage ru
                        WHERE ru.sourceType = 'SO'
                        GROUP BY ru.sourceTransId
                    ) soUsageSum ON soUsageSum.sid = sot.id
                    WHERE soh.companyId = :cid
                      AND (
                            LOWER(CONCAT(COALESCE(soh.code, ''), COALESCE(soh.name, ''), COALESCE(soh.transType, '')))
                            LIKE CONCAT('%', LOWER(:keyword), '%')
                            OR :keyword = '#'
                          )
                      AND (-1 = :siteId OR sot.siteId = :siteId)
                      AND ('#' = :customerCode OR soh.customerCode = :customerCode)
                      AND (:remainingStock = false OR (sot.quantity - COALESCE(soUsageSum.totalQty, 0) > 0))
                      AND (soh.status = 1)
                    ORDER BY soh.createDate DESC
                    """,
            countQuery = """
                    SELECT COUNT(DISTINCT soh.id)
                    FROM SoHeader soh
                    JOIN SoTransaction sot ON sot.headerId = soh.id
                    LEFT JOIN (
                        SELECT ru.sourceTransId AS sid, SUM(ru.quantity) AS totalQty
                        FROM RefUsage ru
                        WHERE ru.sourceType = 'SO'
                        GROUP BY ru.sourceTransId
                    ) soUsageSum ON soUsageSum.sid = sot.id
                    WHERE soh.companyId = :cid
                      AND (
                            LOWER(CONCAT(COALESCE(soh.code, ''), COALESCE(soh.name, ''), COALESCE(soh.transType, '')))
                            LIKE CONCAT('%', LOWER(:keyword), '%')
                            OR :keyword = '#'
                          )
                      AND (-1 = :siteId OR sot.siteId = :siteId)
                      AND ('#' = :customerCode OR soh.customerCode = :customerCode)
                      AND (:remainingStock = false OR (sot.quantity - COALESCE(soUsageSum.totalQty, 0) > 0))
                      AND (soh.status = 1)
                    ORDER BY soh.createDate DESC
                    """
    )
    Page<SoHeaderDTO> searchForRef(
            @Param("cid") Long cid,
            @Param("keyword") String keyword,
            @Param("siteId") Long siteId,
            @Param("customerCode") String customerCode,
            @Param("remainingStock") boolean remainingStock,
            Pageable pageable
    );

    @Query("""
            SELECT NEW com.xdp.so.dto.SoHeaderDTO(
                soh.id, soh.code, soh.name, soh.type, soh.salesStyle, soh.transCode, soh.transType, soh.transaction,
                soh.customerCode, soh.contractNo, soh.debtLimit, soh.applicablePrice, soh.currency, soh.exchangeType,
                soh.exchangeRateEffectDate, soh.exchangeRate, soh.paymentDeadline, soh.shippingDate, soh.invoiceCancelDate,
                soh.totalOrderAmount, soh.totalDiscountValue, soh.totalAmount, soh.requester, soh.orderStatus,
                soh.responsibleId, soh.processInstanceId, soh.state,
                soh.companyId, soh.createDate, soh.createBy, soh.modifiedDate,
                soh.updateBy, soh.version, soh.status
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
                    :statusWork = -1
                    OR (:statusWork = 0 AND soh.createBy = :uid)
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
    Stream<SoHeaderDTO> list(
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
                SELECT
                    COUNT(soh.id) AS countAll,
                    SUM(
                        CASE WHEN EXISTS (
                            SELECT 1
                            FROM WorkflowActivity wa
                            JOIN WorkflowTask wt ON wt.workflowActivityId = wa.id
                            WHERE wa.companyId = :cid
                                AND wa.workflowProcessInstanceId = soh.processInstanceId
                                AND wt.responsibleId = :uid
                                AND wt.status = 0
                        ) THEN 1 ELSE 0 END
                    ) AS countPending,
                    SUM(
                        CASE WHEN EXISTS (
                            SELECT 1
                            FROM WorkflowActivity wa
                            JOIN WorkflowTask wt ON wt.workflowActivityId = wa.id
                            WHERE wa.companyId = :cid
                                AND wa.workflowProcessInstanceId = soh.processInstanceId
                                AND wt.responsibleId = :uid
                                AND wt.status IN (1, 3)
                        ) THEN 1 ELSE 0 END
                    ) AS countApproved,
                    SUM(
                        CASE WHEN soh.createBy = :uid THEN 1 ELSE 0 END
                    ) AS countRequest

                FROM SoHeader soh
                WHERE soh.companyId = :cid
            """)
    TaskCountResponse countTaskSummary(
            @Param("cid") Long cid,
            @Param("uid") String uid
    );

    Optional<SoHeader> findByCompanyIdAndCode(Long cid, String code);

    Optional<SoHeader> findByCompanyIdAndId(Long cid, Long id);

    Stream<SoHeader> findByCompanyIdAndIdIn(Long cid, Set<Long> ids);

    @Query("""
            SELECT DISTINCT NEW com.xdp.so.dto.SoHeaderDTO(
                soh.id, soh.code, soh.name, soh.type, soh.salesStyle, soh.transCode, soh.transType, soh.transaction,
                soh.customerCode, soh.contractNo, soh.debtLimit, soh.applicablePrice, soh.currency, soh.exchangeType,
                soh.exchangeRateEffectDate, soh.exchangeRate, soh.paymentDeadline, soh.shippingDate, soh.invoiceCancelDate,
                soh.totalOrderAmount, soh.totalDiscountValue, soh.totalAmount, soh.requester, soh.orderStatus,
                soh.responsibleId, soh.processInstanceId, soh.state,
                soh.companyId, soh.createDate, soh.createBy, soh.modifiedDate,
                soh.updateBy, soh.version, soh.status
            )
            FROM SoHeader soh
            JOIN SoTransaction sot ON sot.headerId = soh.id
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
                soh.id, soh.code, soh.name, soh.type, soh.salesStyle, soh.transCode, soh.transType, soh.transaction,
                soh.customerCode, soh.contractNo, soh.debtLimit, soh.applicablePrice, soh.currency, soh.exchangeType,
                soh.exchangeRateEffectDate, soh.exchangeRate, soh.paymentDeadline, soh.shippingDate, soh.invoiceCancelDate,
                soh.totalOrderAmount, soh.totalDiscountValue, soh.totalAmount, soh.requester, soh.orderStatus,
                soh.responsibleId, soh.processInstanceId, soh.state,
                soh.companyId, soh.createDate, soh.createBy, soh.modifiedDate,
                soh.updateBy, soh.version, soh.status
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
                soh.id, soh.code, soh.name, soh.type, soh.salesStyle, soh.transCode, soh.transType, soh.transaction,
                soh.customerCode, soh.contractNo, soh.debtLimit, soh.applicablePrice, soh.currency, soh.exchangeType,
                soh.exchangeRateEffectDate, soh.exchangeRate, soh.paymentDeadline, soh.shippingDate, soh.invoiceCancelDate,
                soh.totalOrderAmount, soh.totalDiscountValue, soh.totalAmount, soh.requester, soh.orderStatus,
                soh.responsibleId, soh.processInstanceId, soh.state,
                soh.companyId, soh.createDate, soh.createBy, soh.modifiedDate,
                soh.updateBy, soh.version, soh.status
            )
            FROM SoHeader soh
            WHERE soh.companyId = :cid
                AND (soh.id = :id)
            """)
    Optional<SoHeaderDTO> getById(Long cid, Long id);

    @Query("""
            SELECT NEW com.xdp.so.dto.SoHeaderDTO(
                soh.id, soh.code, soh.name, soh.type, soh.salesStyle, soh.transCode, soh.transType, soh.transaction,
                soh.customerCode, soh.contractNo, soh.debtLimit, soh.applicablePrice, soh.currency, soh.exchangeType,
                soh.exchangeRateEffectDate, soh.exchangeRate, soh.paymentDeadline, soh.shippingDate, soh.invoiceCancelDate,
                soh.totalOrderAmount, soh.totalDiscountValue, soh.totalAmount, soh.requester, soh.orderStatus,
                soh.responsibleId, soh.processInstanceId, soh.state,
                soh.companyId, soh.createDate, soh.createBy, soh.modifiedDate,
                soh.updateBy, soh.version, soh.status
            )
            FROM SoHeader soh
            WHERE soh.companyId = :cid
                AND (soh.code = :code)
            """)
    Optional<SoHeaderDTO> getByCode(Long cid, String code);

    @Query("""
            SELECT NEW com.xdp.so.dto.SoHeaderDTO(
                soh.id, soh.code, soh.name, soh.type, soh.salesStyle, soh.transCode, soh.transType, soh.transaction,
                soh.customerCode, soh.contractNo, soh.debtLimit, soh.applicablePrice, soh.currency, soh.exchangeType,
                soh.exchangeRateEffectDate, soh.exchangeRate, soh.paymentDeadline, soh.shippingDate, soh.invoiceCancelDate,
                soh.totalOrderAmount, soh.totalDiscountValue, soh.totalAmount, soh.requester, soh.orderStatus,
                soh.responsibleId, soh.processInstanceId, soh.state,
                soh.companyId, soh.createDate, soh.createBy, soh.modifiedDate,
                soh.updateBy, soh.version, soh.status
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
