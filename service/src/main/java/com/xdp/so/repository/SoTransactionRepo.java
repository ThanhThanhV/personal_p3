package com.xdp.so.repository;

import com.xdp.lib.repo.BaseRepo;
import com.xdp.scm_so.sdk.dto.SoTransactionDTO;
import com.xdp.so.model.SoTransaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

@Repository
public interface SoTransactionRepo extends BaseRepo<SoTransaction, Long> {

    @Query("""
            SELECT st
            FROM SoTransaction st
            WHERE st.companyId = :companyId
              AND (st.soHeaderId = :soHeaderId)
              AND (:itemId = -1L OR st.itemId = :itemId)
              AND (:siteId = -1L OR st.siteId = :siteId)
              AND (:warehouseId = -1L OR st.warehouseId = :warehouseId)
              AND (:status = -1 OR st.status = :status)
            """)
    Page<SoTransaction> search(
            @Param("companyId") Long companyId,
            @Param("soHeaderId") Long soHeaderId,
            @Param("itemId") Long itemId,
            @Param("siteId") Long siteId,
            @Param("warehouseId") Long warehouseId,
            @Param("status") Integer status,
            Pageable pageable
    );

    @Query("""
            SELECT NEW com.xdp.scm_so.sdk.dto.SoTransactionDTO(
                st.id, st.soHeaderId, sh.code, st.itemId, st.itemName, st.siteId, st.warehouseId,
                st.unit, st.quantity, st.quantityDelivered, st.unitCost, st.totalAmount, st.discount, st.totalAmountDiscount, st.description,
                st.companyId, st.createDate, st.createBy, st.modifiedDate, st.updateBy, st.version, st.status
            )
            FROM SoTransaction st
            JOIN SoHeader sh ON st.soHeaderId = sh.id
            WHERE sh.companyId = :companyId
              AND (-1L = :status OR sh.status = :status)
              AND (
                LOWER(CONCAT(COALESCE(sh.code, ''), COALESCE(sh.name, ''), COALESCE(st.itemName, '')))
                LIKE CONCAT('%', LOWER(:keyword), '%')
                OR :keyword = '#'
              )
              AND (:itemId = -1L OR st.itemId = :itemId)
            """)
    Page<SoTransactionDTO> searchBy(
            @Param("companyId") Long companyId,
            @Param("keyword") String keyword,
            @Param("itemId") Long itemId,
            @Param("status") Integer status,
            Pageable pageable
    );

    Optional<SoTransaction> findByCompanyIdAndId(Long cid, Long id);

    Stream<SoTransaction> findByCompanyIdAndSoHeaderId(Long cid, Long soHeaderId);

    Stream<SoTransaction> findByCompanyIdAndIdIn(Long cid, Set<Long> ids);

    void deleteByCompanyIdAndIdIn(Long companyId, Set<Long> ids);

    @Query("""
            SELECT st
            FROM SoTransaction st
            WHERE st.companyId = :companyId
              AND (st.soHeaderId = :soHeaderId)
              AND (-1 IN :ignoreIds OR st.id NOT IN :ignoreIds)
            """)
    Stream<SoTransaction> getSoTransactionBy(
            @Param("companyId") Long companyId,
            @Param("soHeaderId") Long soHeaderId,
            @Param("ignoreIds") Set<Long> ignoreIds
    );

    @Query("""
            SELECT NEW com.xdp.scm_so.sdk.dto.SoTransactionDTO(
                st.id, st.soHeaderId, sh.code, st.itemId, st.itemName, st.siteId, st.warehouseId,
                st.unit, st.quantity, st.quantityDelivered, st.unitCost, st.totalAmount, st.discount, st.totalAmountDiscount, st.description,
                st.companyId, st.createDate, st.createBy, st.modifiedDate, st.updateBy, st.version, st.status
            )
            FROM SoTransaction st
            JOIN SoHeader sh ON st.soHeaderId = sh.id
            WHERE st.companyId = :companyId
              AND (sh.code = :poHeaderCode)
              AND (-1 = :status OR st.status = :status)
            """)
    Stream<SoTransactionDTO> getSoTransactionBy(
            @Param("companyId") Long companyId,
            @Param("poHeaderCode") String poHeaderCode,
            @Param("status") Integer status
    );

    @Query("""
            SELECT NEW com.xdp.scm_so.sdk.dto.SoTransactionDTO(
                st.id, st.soHeaderId, sh.code, st.itemId, st.itemName, st.siteId, st.warehouseId,
                st.unit, st.quantity, st.quantityDelivered, st.unitCost, st.totalAmount, st.discount, st.totalAmountDiscount, st.description,
                st.companyId, st.createDate, st.createBy, st.modifiedDate, st.updateBy, st.version, st.status
            )
            FROM SoTransaction st
            JOIN SoHeader sh ON st.soHeaderId = sh.id
            WHERE st.companyId = :companyId
              AND (-1 = :soHeaderId OR st.soHeaderId = :soHeaderId)
              AND (-1 IN :ids OR st.id IN :ids)
              AND (-1 IN :soHeaderIds OR st.soHeaderId IN :soHeaderIds)
              AND (-1 = :status OR st.status = :status)
            """)
    Stream<SoTransactionDTO> getSoTransactionBy(
            @Param("companyId") Long companyId,
            @Param("soHeaderId") Long soHeaderId,
            @Param("ids") Set<Long> ids,
            @Param("soHeaderIds") Set<Long> soHeaderIds,
            @Param("status") Integer status
    );

}
