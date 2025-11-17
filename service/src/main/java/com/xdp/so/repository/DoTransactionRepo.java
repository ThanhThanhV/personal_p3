package com.xdp.so.repository;

import com.xdp.lib.repo.BaseRepo;
import com.xdp.scm_so.sdk.dto.DoTransactionDTO;
import com.xdp.so.model.DoTransaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

@Repository
public interface DoTransactionRepo extends BaseRepo<DoTransaction, Long> {

    @Query("""
            SELECT NEW com.xdp.scm_so.sdk.dto.DoTransactionDTO(
                dot.id, dot.code, dot.doHeaderId, doh.code, dot.soHeaderCode, dot.soHeaderId, dot.soTransactionId,
                dot.refId, dot.refCode, dot.refHeaderCode,
                dot.itemId, dot.itemCode, dot.itemName, dot.siteId, dot.warehouseId, dot.unit,
                sot.quantity, sot.quantityDelivered, dot.quantity, dot.invQuantityReceived,
                dot.unitCost, dot.totalAmount, dot.description,
                dot.companyId, dot.createDate, dot.createBy, dot.modifiedDate,
                dot.updateBy, dot.version, dot.status
            )
            FROM DoTransaction dot
            JOIN DoHeader doh ON dot.doHeaderId = doh.id
            LEFT JOIN SoTransaction sot ON dot.soTransactionId = sot.id
            WHERE dot.companyId = :companyId
              AND (dot.doHeaderId = :doHeaderId)
              AND (:itemId = -1L OR dot.itemId = :itemId)
              AND (:siteId = -1L OR dot.siteId = :siteId)
              AND (:warehouseId = -1L OR dot.warehouseId = :warehouseId)
              AND (:status = -1 OR dot.status = :status)
              AND (:remainingStock = false OR (dot.quantity - COALESCE(dot.invQuantityReceived, 0) > 0))
            """)
    Page<DoTransactionDTO> search(
            @Param("companyId") Long companyId,
            @Param("doHeaderId") Long doHeaderId,
            @Param("itemId") Long itemId,
            @Param("siteId") Long siteId,
            @Param("warehouseId") Long warehouseId,
            @Param("remainingStock") boolean remainingStock,
            @Param("status") Integer status,
            Pageable pageable
    );

    Optional<DoTransaction> findByCompanyIdAndId(Long cid, Long id);

    Stream<DoTransaction> findByCompanyIdAndIdIn(Long cid, Set<Long> ids);

    Stream<DoTransaction> findByCompanyIdAndCodeIn(Long cid, Set<String> codes);

    Stream<DoTransaction> findByCompanyIdAndDoHeaderId(Long cid, Long doHeaderId);

    boolean existsByCompanyIdAndDoHeaderId(Long companyId, Long doHeaderId);

    void deleteByCompanyIdAndIdIn(Long companyId, Set<Long> ids);

    @Query("""
            SELECT dot
            FROM DoTransaction dot
            WHERE dot.companyId = :companyId
              AND (dot.doHeaderId = :doHeaderId)
              AND (-1 IN :ignoreIds OR dot.id NOT IN :ignoreIds)
            """)
    Stream<DoTransaction> getDoTransactionBy(
            @Param("companyId") Long companyId,
            @Param("doHeaderId") Long doHeaderId,
            @Param("ignoreIds") Set<Long> ignoreIds
    );

    @Query("""
            SELECT NEW com.xdp.scm_so.sdk.dto.DoTransactionDTO(
                dot.id, dot.code, dot.doHeaderId, doh.code, dot.soHeaderCode, dot.soHeaderId, dot.soTransactionId,
                dot.refId, dot.refCode, dot.refHeaderCode,
                dot.itemId, dot.itemCode, dot.itemName, dot.siteId, dot.warehouseId, dot.unit,
                sot.quantity, sot.quantityDelivered, dot.quantity, dot.invQuantityReceived,
                dot.unitCost, dot.totalAmount, dot.description,
                dot.companyId, dot.createDate, dot.createBy, dot.modifiedDate,
                dot.updateBy, dot.version, dot.status
            )
            FROM DoTransaction dot
            JOIN DoHeader doh ON dot.doHeaderId = doh.id
            LEFT JOIN SoTransaction sot ON dot.soTransactionId = sot.id
            WHERE dot.companyId = :cid
              AND (dot.code = :code)
              AND (dot.status IN (1, 2, 5))
            """)
    Optional<DoTransactionDTO> getByCode(
            @Param("cid") Long cid,
            @Param("code") String code
    );

    @Query("""
            SELECT NEW com.xdp.scm_so.sdk.dto.DoTransactionDTO(
                dot.id, dot.code, dot.doHeaderId, doh.code, dot.soHeaderCode, dot.soHeaderId, dot.soTransactionId,
                dot.refId, dot.refCode, dot.refHeaderCode,
                dot.itemId, dot.itemCode, dot.itemName, dot.siteId, dot.warehouseId, dot.unit,
                sot.quantity, sot.quantityDelivered, dot.quantity, dot.invQuantityReceived,
                dot.unitCost, dot.totalAmount, dot.description,
                dot.companyId, dot.createDate, dot.createBy, dot.modifiedDate,
                dot.updateBy, dot.version, dot.status
            )
            FROM DoTransaction dot
            JOIN DoHeader doh ON dot.doHeaderId = doh.id
            LEFT JOIN SoTransaction sot ON dot.soTransactionId = sot.id
            WHERE dot.companyId = :cid
              AND (dot.code IN :codes)
              AND (dot.status IN (1, 2, 5))
            """)
    Stream<DoTransactionDTO> getByCodes(
            @Param("cid") Long cid,
            @Param("codes") Set<String> codes
    );

    @Query("""
            SELECT NEW com.xdp.scm_so.sdk.dto.DoTransactionDTO(
                dot.id, dot.code, dot.doHeaderId, doh.code, dot.soHeaderCode, dot.soHeaderId, dot.soTransactionId,
                dot.refId, dot.refCode, dot.refHeaderCode,
                dot.itemId, dot.itemCode, dot.itemName, dot.siteId, dot.warehouseId, dot.unit,
                sot.quantity, sot.quantityDelivered, dot.quantity, dot.invQuantityReceived,
                dot.unitCost, dot.totalAmount, dot.description,
                dot.companyId, dot.createDate, dot.createBy, dot.modifiedDate,
                dot.updateBy, dot.version, dot.status
            )
            FROM DoTransaction dot
            JOIN DoHeader doh ON dot.doHeaderId = doh.id
            LEFT JOIN SoTransaction sot ON dot.soTransactionId = sot.id
            WHERE dot.companyId = :companyId
              AND (doh.code = :doHeaderCode)
              AND (-1 = :status OR dot.status = :status)
            """)
    Stream<DoTransactionDTO> getDoTransactionDTOsBy(
            @Param("companyId") Long companyId,
            @Param("doHeaderCode") String doHeaderCode,
            @Param("status") Integer status
    );

    @Query("""
            SELECT NEW com.xdp.scm_so.sdk.dto.DoTransactionDTO(
                dot.id, dot.code, dot.doHeaderId, doh.code, dot.soHeaderCode, dot.soHeaderId, dot.soTransactionId,
                dot.refId, dot.refCode, dot.refHeaderCode,
                dot.itemId, dot.itemCode, dot.itemName, dot.siteId, dot.warehouseId, dot.unit,
                sot.quantity, sot.quantityDelivered, dot.quantity, dot.invQuantityReceived,
                dot.unitCost, dot.totalAmount, dot.description,
                dot.companyId, dot.createDate, dot.createBy, dot.modifiedDate,
                dot.updateBy, dot.version, dot.status
            )
            FROM DoTransaction dot
            JOIN DoHeader doh ON dot.doHeaderId = doh.id
            LEFT JOIN SoTransaction sot ON dot.soTransactionId = sot.id
            WHERE dot.companyId = :companyId
              AND (-1 = :doHeaderId OR dot.doHeaderId = :doHeaderId)
              AND (-1 IN :ids OR dot.id IN :ids)
              AND (-1 IN :doHeaderIds OR dot.doHeaderId IN :doHeaderIds)
              AND (-1 = :status OR dot.status = :status)
            """)
    Stream<DoTransactionDTO> getDoTransactionDTOsBy(
            @Param("companyId") Long companyId,
            @Param("doHeaderId") Long doHeaderId,
            @Param("ids") Set<Long> ids,
            @Param("doHeaderIds") Set<Long> doHeaderIds,
            @Param("status") Integer status
    );

    @Query("""
SELECT NEW com.xdp.scm_so.sdk.dto.DoTransactionDTO(
                dot.id, dot.code, dot.doHeaderId, doh.code, dot.soHeaderCode, dot.soHeaderId, dot.soTransactionId,
                dot.refId, dot.refCode, dot.refHeaderCode,
                dot.itemId, dot.itemCode, dot.itemName, dot.siteId, dot.warehouseId, dot.unit,
                sot.quantity, sot.quantityDelivered, dot.quantity, dot.invQuantityReceived,
                dot.unitCost, dot.totalAmount, dot.description,
                dot.companyId, dot.createDate, dot.createBy, dot.modifiedDate,
                dot.updateBy, dot.version, dot.status
            )
            FROM DoTransaction dot
            JOIN DoHeader doh ON dot.doHeaderId = doh.id
            LEFT JOIN SoTransaction sot ON dot.soTransactionId = sot.id
            WHERE dot.companyId = :companyId
              AND (-1 IN :doHeaderId OR doh.id IN :doHeaderId)
              AND (-1 IN :ignoreIds OR dot.id NOT IN :ignoreIds)
            """)
    Stream<DoTransactionDTO> getDoTransactionDTOsBy(
            @Param("companyId") Long companyId,
            @Param("doHeaderId") Long doHeaderId,
            @Param("ignoreIds") Set<Long> ignoreIds
    );

    @Query("""
            SELECT NEW com.xdp.scm_so.sdk.dto.DoTransactionDTO(
                dot.id, dot.code, dot.doHeaderId, doh.code, dot.soHeaderCode, dot.soHeaderId, dot.soTransactionId,
                dot.refId, dot.refCode, dot.refHeaderCode,
                dot.itemId, dot.itemCode, dot.itemName, dot.siteId, dot.warehouseId, dot.unit,
                sot.quantity, sot.quantityDelivered, dot.quantity, dot.invQuantityReceived,
                dot.unitCost, dot.totalAmount, dot.description,
                dot.companyId, dot.createDate, dot.createBy, dot.modifiedDate,
                dot.updateBy, dot.version, dot.status
            )
            FROM DoTransaction dot
            JOIN DoHeader doh ON dot.doHeaderId = doh.id
            LEFT JOIN SoTransaction sot ON dot.soTransactionId = sot.id
            WHERE dot.companyId = :cid
              AND (-1 = :siteId OR dot.siteId = :siteId)
              AND (dot.doHeaderId IN :headerIds)
              AND (doh.status = 1)
            """)
    Stream<DoTransactionDTO> getListDataByHeaderIds(
            @Param("cid") Long cid,
            @Param("siteId") Long siteId,
            @Param("headerIds") Set<Long> headerIds
    );

    @Query("""
            SELECT NEW com.xdp.scm_so.sdk.dto.DoTransactionDTO(
                dot.id, dot.code, dot.doHeaderId, doh.code, dot.soHeaderCode, dot.soHeaderId, dot.soTransactionId,
                dot.refId, dot.refCode, dot.refHeaderCode,
                dot.itemId, dot.itemCode, dot.itemName, dot.siteId, dot.warehouseId, dot.unit,
                sot.quantity, sot.quantityDelivered, dot.quantity, dot.invQuantityReceived,
                dot.unitCost, dot.totalAmount, dot.description,
                dot.companyId, dot.createDate, dot.createBy, dot.modifiedDate,
                dot.updateBy, dot.version, dot.status
            )
            FROM DoTransaction dot
            JOIN DoHeader doh ON dot.doHeaderId = doh.id
            LEFT JOIN SoTransaction sot ON dot.soTransactionId = sot.id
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

    @Query("""
                SELECT COALESCE(SUM(dot.quantity), 0)
                FROM DoTransaction dot
                JOIN DoHeader doh ON doh.id = dot.doHeaderId
                WHERE dot.companyId = :companyId
                    AND (dot.soTransactionId = :soTransactionId)
                    AND (-1 = :ignoreId OR dot.id <> :ignoreId)
                    AND (doh.status NOT IN (0, 3, 4))
            """)
    Double sumQuantityDeliveredBySoTransactionId(
            @Param("companyId") Long companyId,
            @Param("ignoreId") Long ignoreId,
            @Param("soTransactionId") Long soTransactionId
    );

    @Query("""
                SELECT dot.soTransactionId, COALESCE(SUM(dot.quantity), 0)
                FROM DoTransaction dot
                JOIN DoHeader doh ON doh.id = dot.doHeaderId
                WHERE dot.companyId = :companyId
                  AND (dot.soTransactionId IN :soTransactionIds)
                  AND (doh.status NOT IN (0, 3, 4))
                GROUP BY dot.soTransactionId
            """)
    List<Object[]> sumQuantityDeliveredBySoTransactionIds(
            @Param("companyId") Long companyId,
            @Param("soTransactionIds") Set<Long> soTransactionIds
    );

    @Query("""
                SELECT COALESCE(SUM(dot.totalAmount), 0)
                FROM DoTransaction dot
                WHERE dot.companyId = :cid
                  AND dot.soHeaderId = :headerId
                  AND (:ignoreIds IS NULL OR dot.id NOT IN :ignoreIds)
            """)
    Object[] getTotalAndDiscount(@Param("cid") Long cid,
                                 @Param("headerId") Long headerId,
                                 @Param("ignoreIds") Set<Long> ignoreIds);

}
