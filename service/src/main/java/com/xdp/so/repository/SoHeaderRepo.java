package com.xdp.so.repository;

import com.xdp.lib.repo.BaseRepo;
import com.xdp.scm_so.sdk.dto.SoHeaderDTO;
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
            SELECT sh
            FROM SoHeader sh
            WHERE sh.companyId = :companyId
                 AND (
                        LOWER(CONCAT(COALESCE(sh.code, ''), COALESCE(sh.name, '')))
                        LIKE CONCAT('%', LOWER(:keyword), '%')
                        OR :keyword = '#'
                      )
                 AND (:transType = '#' OR sh.transType = :transType)
                 AND (:status = -1 OR sh.status = :status)
                 AND (sh.createDate >= COALESCE(:fromDate, sh.createDate))
                 AND (sh.createDate <= COALESCE(:toDate, sh.createDate))
                 AND (sh.shippingDate >= COALESCE(:fromShippingDate, sh.shippingDate))
                 AND (sh.shippingDate <= COALESCE(:toShippingDate, sh.shippingDate))
                 AND (:fromTotalAmount IS NULL OR :fromTotalAmount = -1 OR sh.totalAmount >= :fromTotalAmount)
                 AND (:toTotalAmount IS NULL OR :toTotalAmount = -1 OR sh.totalAmount <= :toTotalAmount)
            """)
    Page<SoHeader> search(
            @Param("companyId") Long companyId,
            @Param("keyword") String keyword,
            @Param("transType") String transType,
            @Param("fromDate") Date fromDate,
            @Param("toDate") Date toDate,
            @Param("fromShippingDate") Date fromShippingDate,
            @Param("toShippingDate") Date toShippingDate,
            @Param("fromTotalAmount") BigDecimal fromTotalAmount,
            @Param("toTotalAmount") BigDecimal toTotalAmount,
            @Param("status") Integer status,
            Pageable pageable
    );

    @Query("""
            SELECT sh
            FROM SoHeader sh
            WHERE sh.companyId = :companyId
              AND (
                    LOWER(CONCAT(COALESCE(sh.code, ''), COALESCE(sh.name, ''), COALESCE(sh.transType, '')))
                    LIKE CONCAT('%', LOWER(:keyword), '%')
                    OR :keyword = '#'
                  )
              AND (sh.status = 1)
            """)
    Page<SoHeader> searchForRef(
            @Param("companyId") Long companyId,
            @Param("keyword") String keyword,
            Pageable pageable
    );

    Optional<SoHeader> findByCompanyIdAndCode(Long cid, String code);

    Optional<SoHeader> findByCompanyIdAndId(Long cid, Long id);

    Stream<SoHeader> findByCompanyIdAndIdIn(Long cid, Set<Long> ids);

    @Query("""
            SELECT NEW com.xdp.scm_so.sdk.dto.SoHeaderDTO(
                soh.id, soh.code, soh.name, soh.type, soh.salesStyle, soh.transType, soh.customerCode,
                soh.debtLimit, soh.applicablePrice, soh.currency, soh.exchangeType, soh.exchangeRateEffectDate,
                soh.exchangeRate, soh.paymentDeadline, soh.shippingDate, soh.invoiceCancelDate,
                soh.totalOrderAmount, soh.totalDiscountValue, soh.totalAmount, soh.requester,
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
            SELECT sh
            FROM SoHeader sh
            WHERE sh.companyId = :cid
              AND (sh.processInstanceId = :processInstanceId
                   OR (:processInstanceId = 0L AND sh.id = :id))
              AND (sh.id = :id
                   OR (:id = 0 AND sh.processInstanceId = :processInstanceId))
            """)
    Optional<SoHeader> findByCompanyIdAndIdOrProcessInstanceId(Long cid, Long id, Long processInstanceId);

}
