package com.xdp.so.repository;

import com.xdp.lib.repo.BaseRepo;
import com.xdp.so.dto.DoTransactionDTO;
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
                sot.quantity, sot.quantityDelivered, dot.quantity, dot.invQuantityReceived,
                dot.unitCost, dot.totalAmount, dot.description,
                dot.companyId, dot.createDate, dot.createBy, dot.modifiedDate,
                dot.updateBy, dot.version, dot.status
            )
            FROM DoTransaction dot
            JOIN DoHeader doh ON dot.headerId = doh.id
            LEFT JOIN SoTransaction sot ON dot.refId = sot.id
            WHERE dot.companyId = :companyId
              AND (dot.headerId = :headerId)
              AND (:itemId = -1L OR dot.itemId = :itemId)
              AND (:siteId = -1L OR dot.siteId = :siteId)
              AND (:warehouseId = -1L OR dot.warehouseId = :warehouseId)
              AND (:status = -1 OR dot.status = :status)
              AND (:remainingStock = false OR (dot.quantity - COALESCE(dot.invQuantityReceived, 0) > 0))
            """)
    Page<DoTransactionDTO> search(
            @Param("companyId") Long companyId,
            @Param("headerId") Long headerId,
            @Param("itemId") Long itemId,
            @Param("siteId") Long siteId,
            @Param("warehouseId") Long warehouseId,
            @Param("remainingStock") boolean remainingStock,
            @Param("status") Integer status,
            Pageable pageable
    );

    @Query("""
            SELECT NEW com.xdp.so.dto.DoTransactionDTO(
                dot.id, dot.code, doh.id, doh.code,
                dot.refId, dot.refCode, dot.refHeaderCode,
                dot.itemId, dot.itemCode, dot.itemName, dot.siteId, dot.warehouseId, dot.unit,
                sot.quantity, sot.quantityDelivered, dot.quantity, dot.invQuantityReceived,
                dot.unitCost, dot.totalAmount, dot.description,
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

    boolean existsByCompanyIdAndHeaderId(Long companyId, Long headerId);

    void deleteByCompanyIdAndIdIn(Long companyId, Set<Long> ids);

    @Query("""
            SELECT dot
            FROM DoTransaction dot
            WHERE dot.companyId = :companyId
              AND (dot.headerId = :headerId)
              AND (-1 IN :ignoreIds OR dot.id NOT IN :ignoreIds)
            """)
    Stream<DoTransaction> getDoTransactionBy(
            @Param("companyId") Long companyId,
            @Param("headerId") Long headerId,
            @Param("ignoreIds") Set<Long> ignoreIds
    );

    @Query("""
            SELECT NEW com.xdp.so.dto.DoTransactionDTO(
                dot.id, dot.code, doh.id, doh.code,
                dot.refId, dot.refCode, dot.refHeaderCode,
                dot.itemId, dot.itemCode, dot.itemName, dot.siteId, dot.warehouseId, dot.unit,
                sot.quantity, sot.quantityDelivered, dot.quantity, dot.invQuantityReceived,
                dot.unitCost, dot.totalAmount, dot.description,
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
                sot.quantity, sot.quantityDelivered, dot.quantity, dot.invQuantityReceived,
                dot.unitCost, dot.totalAmount, dot.description,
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
                sot.quantity, sot.quantityDelivered, dot.quantity, dot.invQuantityReceived,
                dot.unitCost, dot.totalAmount, dot.description,
                dot.companyId, dot.createDate, dot.createBy, dot.modifiedDate,
                dot.updateBy, dot.version, dot.status
            )
            FROM DoTransaction dot
            JOIN DoHeader doh ON dot.headerId = doh.id
            LEFT JOIN SoTransaction sot ON dot.refId = sot.id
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
            SELECT NEW com.xdp.so.dto.DoTransactionDTO(
                dot.id, dot.code, doh.id, doh.code,
                dot.refId, dot.refCode, dot.refHeaderCode,
                dot.itemId, dot.itemCode, dot.itemName, dot.siteId, dot.warehouseId, dot.unit,
                sot.quantity, sot.quantityDelivered, dot.quantity, dot.invQuantityReceived,
                dot.unitCost, dot.totalAmount, dot.description,
                dot.companyId, dot.createDate, dot.createBy, dot.modifiedDate,
                dot.updateBy, dot.version, dot.status
            )
            FROM DoTransaction dot
            JOIN DoHeader doh ON dot.headerId = doh.id
            LEFT JOIN SoTransaction sot ON dot.refId = sot.id
            WHERE dot.companyId = :companyId
              AND (-1 = :headerId OR dot.headerId = :headerId)
              AND (-1 IN :ids OR dot.id IN :ids)
              AND (-1 IN :headerIds OR dot.headerId IN :headerIds)
              AND (-1 = :status OR dot.status = :status)
            """)
    Stream<DoTransactionDTO> getDoTransactionDTOsBy(
            @Param("companyId") Long companyId,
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
                sot.quantity, sot.quantityDelivered, dot.quantity, dot.invQuantityReceived,
                dot.unitCost, dot.totalAmount, dot.description,
                dot.companyId, dot.createDate, dot.createBy, dot.modifiedDate,
                dot.updateBy, dot.version, dot.status
            )
            FROM DoTransaction dot
            JOIN DoHeader doh ON dot.headerId = doh.id
            LEFT JOIN SoTransaction sot ON dot.refId = sot.id
            WHERE dot.companyId = :companyId
              AND (-1 IN :headerId OR doh.id IN :headerId)
              AND (-1 IN :ignoreIds OR dot.id NOT IN :ignoreIds)
            """)
    Stream<DoTransactionDTO> getDoTransactionDTOsBy(
            @Param("companyId") Long companyId,
            @Param("headerId") Long headerId,
            @Param("ignoreIds") Set<Long> ignoreIds
    );

    @Query("""
            SELECT NEW com.xdp.so.dto.DoTransactionDTO(
                dot.id, dot.code, doh.id, doh.code,
                dot.refId, dot.refCode, dot.refHeaderCode,
                dot.itemId, dot.itemCode, dot.itemName, dot.siteId, dot.warehouseId, dot.unit,
                sot.quantity, sot.quantityDelivered, dot.quantity, dot.invQuantityReceived,
                dot.unitCost, dot.totalAmount, dot.description,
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
                sot.quantity, sot.quantityDelivered, dot.quantity, dot.invQuantityReceived,
                dot.unitCost, dot.totalAmount, dot.description,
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

    /*@Query("""
                SELECT COALESCE(SUM(dot.quantity), 0)
                FROM DoTransaction dot
                JOIN DoHeader doh ON doh.id = dot.headerId
                WHERE dot.companyId = :companyId
                    AND (dot.refId = :soTransactionId)
                    AND (-1 = :ignoreId OR dot.id <> :ignoreId)
                    AND (doh.status NOT IN (0, 3, 4))
            """)
    Double sumQuantityDeliveredBySoTransactionId(
            @Param("companyId") Long companyId,
            @Param("ignoreId") Long ignoreId,
            @Param("soTransactionId") Long soTransactionId
    );*/

    /*@Query("""
                SELECT dot.refId, COALESCE(SUM(dot.quantity), 0)
                FROM DoTransaction dot
                JOIN DoHeader doh ON doh.id = dot.headerId
                WHERE dot.companyId = :companyId
                  AND (dot.refId IN :soTransactionIds)
                  AND (doh.status NOT IN (0, 3, 4))
                GROUP BY dot.refId
            """)
    List<Object[]> sumQuantityDeliveredBySoTransactionIds(
            @Param("companyId") Long companyId,
            @Param("soTransactionIds") Set<Long> soTransactionIds
    );*/

    /*@Query("""
                SELECT COALESCE(SUM(dot.totalAmount), 0)
                FROM DoTransaction dot
                WHERE dot.companyId = :cid
                  AND dot.refHeaderCode = :headerCode
                  AND (:ignoreIds IS NULL OR dot.id NOT IN :ignoreIds)
            """)
    Object[] getTotalAndDiscount(@Param("cid") Long cid,
                                 @Param("headerCode") String headerCode,
                                 @Param("ignoreIds") Set<Long> ignoreIds);*/

}
