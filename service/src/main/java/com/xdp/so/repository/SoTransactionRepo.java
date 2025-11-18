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
            SELECT NEW com.xdp.scm_so.sdk.dto.SoTransactionDTO(
                sot.id, sot.code, sot.soHeaderId, soh.code, sot.itemId, sot.itemCode, sot.itemName, sot.siteId, sot.warehouseId,
                sot.unit, sot.quantity, sot.quantityDelivered, sot.unitCost, sot.totalAmount, sot.discount, sot.totalAmountDiscount, sot.description,
                sot.companyId, sot.createDate, sot.createBy, sot.modifiedDate, sot.updateBy, sot.version, sot.status
            )
            FROM SoTransaction sot
            JOIN SoHeader soh ON sot.soHeaderId = soh.id
            WHERE sot.companyId = :companyId
              AND (sot.soHeaderId = :soHeaderId)
              AND (:itemId = -1L OR sot.itemId = :itemId)
              AND (:siteId = -1L OR sot.siteId = :siteId)
              AND (:warehouseId = -1L OR sot.warehouseId = :warehouseId)
              AND (:remainingStock = false OR (sot.quantity - COALESCE(sot.quantityDelivered, 0) > 0))
              AND (:status = -1 OR sot.status = :status)
            """)
    Page<SoTransactionDTO> search(
            @Param("companyId") Long companyId,
            @Param("soHeaderId") Long soHeaderId,
            @Param("itemId") Long itemId,
            @Param("siteId") Long siteId,
            @Param("warehouseId") Long warehouseId,
            @Param("remainingStock") boolean remainingStock,
            @Param("status") Integer status,
            Pageable pageable
    );

    @Query("""
            SELECT NEW com.xdp.scm_so.sdk.dto.SoTransactionDTO(
                sot.id, sot.code, sot.soHeaderId, soh.code, sot.itemId, sot.itemCode, sot.itemName, sot.siteId, sot.warehouseId,
                sot.unit, sot.quantity, sot.quantityDelivered, sot.unitCost, sot.totalAmount, sot.discount, sot.totalAmountDiscount, sot.description,
                sot.companyId, sot.createDate, sot.createBy, sot.modifiedDate, sot.updateBy, sot.version, sot.status
            )
            FROM SoTransaction sot
            JOIN SoHeader soh ON sot.soHeaderId = soh.id
            WHERE sot.companyId = :companyId
              AND (-1L = :status OR soh.status = :status)
              AND (
                LOWER(CONCAT(COALESCE(soh.code, ''), COALESCE(soh.name, ''), COALESCE(sot.itemName, '')))
                LIKE CONCAT('%', LOWER(:keyword), '%')
                OR :keyword = '#'
              )
              AND (:itemId = -1L OR sot.itemId = :itemId)
            """)
    Page<SoTransactionDTO> searchBy(
            @Param("companyId") Long companyId,
            @Param("keyword") String keyword,
            @Param("itemId") Long itemId,
            @Param("status") Integer status,
            Pageable pageable
    );

    @Query("""
            SELECT NEW com.xdp.scm_so.sdk.dto.SoTransactionDTO(
                sot.id, sot.code, sot.soHeaderId, soh.code, sot.itemId, sot.itemCode, sot.itemName, sot.siteId, sot.warehouseId,
                sot.unit, sot.quantity, sot.quantityDelivered, sot.unitCost, sot.totalAmount, sot.discount, sot.totalAmountDiscount, sot.description,
                sot.companyId, sot.createDate, sot.createBy, sot.modifiedDate, sot.updateBy, sot.version, sot.status
            )
            FROM SoTransaction sot
            JOIN SoHeader soh ON sot.soHeaderId = soh.id
            WHERE sot.companyId = :cid
              AND (sot.id IN (:ids))
            """)
    Stream<SoTransactionDTO> getByIds(@Param("cid") Long cid, @Param("ids") Set<Long> ids);

    Optional<SoTransaction> findByCompanyIdAndId(Long cid, Long id);

    Stream<SoTransaction> findByCompanyIdAndSoHeaderId(Long cid, Long soHeaderId);

    Stream<SoTransaction> findByCompanyIdAndIdIn(Long cid, Set<Long> ids);

    boolean existsByCompanyIdAndSoHeaderId(Long companyId, Long soHeaderId);

    void deleteByCompanyIdAndIdIn(Long companyId, Set<Long> ids);

    @Query("""
            SELECT sot
            FROM SoTransaction sot
            WHERE sot.companyId = :companyId
              AND (sot.soHeaderId = :soHeaderId)
              AND (-1 IN :ignoreIds OR sot.id NOT IN :ignoreIds)
            """)
    Stream<SoTransaction> getSoTransactionBy(
            @Param("companyId") Long companyId,
            @Param("soHeaderId") Long soHeaderId,
            @Param("ignoreIds") Set<Long> ignoreIds
    );

    @Query("""
            SELECT NEW com.xdp.scm_so.sdk.dto.SoTransactionDTO(
                sot.id, sot.code, sot.soHeaderId, soh.code, sot.itemId, sot.itemCode, sot.itemName, sot.siteId, sot.warehouseId,
                sot.unit, sot.quantity, sot.quantityDelivered, sot.unitCost, sot.totalAmount, sot.discount, sot.totalAmountDiscount, sot.description,
                sot.companyId, sot.createDate, sot.createBy, sot.modifiedDate, sot.updateBy, sot.version, sot.status
            )
            FROM SoTransaction sot
            JOIN SoHeader soh ON sot.soHeaderId = soh.id
            WHERE sot.companyId = :companyId
              AND (soh.id = :soHeaderId)
            """)
    Stream<SoTransactionDTO> getSoTransactionDTOsBy(
            @Param("companyId") Long companyId,
            @Param("soHeaderId") Long soHeaderId
    );

    @Query("""
            SELECT NEW com.xdp.scm_so.sdk.dto.SoTransactionDTO(
                sot.id, sot.code, sot.soHeaderId, soh.code, sot.itemId, sot.itemCode, sot.itemName, sot.siteId, sot.warehouseId,
                sot.unit, sot.quantity, sot.quantityDelivered, sot.unitCost, sot.totalAmount, sot.discount, sot.totalAmountDiscount, sot.description,
                sot.companyId, sot.createDate, sot.createBy, sot.modifiedDate, sot.updateBy, sot.version, sot.status
            )
            FROM SoTransaction sot
            JOIN SoHeader soh ON sot.soHeaderId = soh.id
            WHERE sot.companyId = :companyId
              AND (soh.code = :poHeaderCode)
              AND (-1 = :status OR sot.status = :status)
            """)
    Stream<SoTransactionDTO> getSoTransactionDTOsBy(
            @Param("companyId") Long companyId,
            @Param("poHeaderCode") String poHeaderCode,
            @Param("status") Integer status
    );

    @Query("""
            SELECT NEW com.xdp.scm_so.sdk.dto.SoTransactionDTO(
                sot.id, sot.code, sot.soHeaderId, soh.code, sot.itemId, sot.itemCode, sot.itemName, sot.siteId, sot.warehouseId,
                sot.unit, sot.quantity, sot.quantityDelivered, sot.unitCost, sot.totalAmount, sot.discount, sot.totalAmountDiscount, sot.description,
                sot.companyId, sot.createDate, sot.createBy, sot.modifiedDate, sot.updateBy, sot.version, sot.status
            )
            FROM SoTransaction sot
            JOIN SoHeader soh ON sot.soHeaderId = soh.id
            WHERE sot.companyId = :companyId
              AND (-1 = :soHeaderId OR sot.soHeaderId = :soHeaderId)
              AND (-1 IN :ids OR sot.id IN :ids)
              AND (-1 IN :soHeaderIds OR sot.soHeaderId IN :soHeaderIds)
              AND (-1 = :status OR sot.status = :status)
            """)
    Stream<SoTransactionDTO> getSoTransactionDTOsBy(
            @Param("companyId") Long companyId,
            @Param("soHeaderId") Long soHeaderId,
            @Param("ids") Set<Long> ids,
            @Param("soHeaderIds") Set<Long> soHeaderIds,
            @Param("status") Integer status
    );

    @Query("""
            SELECT NEW com.xdp.scm_so.sdk.dto.SoTransactionDTO(
                sot.id, sot.code, sot.soHeaderId, soh.code, sot.itemId, sot.itemCode, sot.itemName, sot.siteId, sot.warehouseId,
                sot.unit, sot.quantity, sot.quantityDelivered, sot.unitCost, sot.totalAmount, sot.discount, sot.totalAmountDiscount, sot.description,
                sot.companyId, sot.createDate, sot.createBy, sot.modifiedDate, sot.updateBy, sot.version, sot.status
            )
            FROM SoTransaction sot
            JOIN SoHeader soh ON sot.soHeaderId = soh.id
            WHERE sot.companyId = :companyId
              AND (-1 IN :soHeaderIds OR sot.soHeaderId IN :soHeaderIds)
              AND (-1 IN :ignoreIds OR sot.id NOT IN :ignoreIds)
              AND (-1 = :status OR sot.status = :status)
            """)
    Stream<SoTransactionDTO> getSoTransactionDTOsBy(
            @Param("companyId") Long companyId,
            @Param("soHeaderIds") Set<Long> soHeaderIds,
            @Param("ignoreIds") Set<Long> ignoreIds,
            @Param("status") Integer status
    );

    @Query("""
            SELECT NEW com.xdp.scm_so.sdk.dto.SoTransactionDTO(
                sot.id, sot.code, sot.soHeaderId, soh.code, sot.itemId, sot.itemCode, sot.itemName, sot.siteId, sot.warehouseId,
                sot.unit, sot.quantity, sot.quantityDelivered, sot.unitCost, sot.totalAmount, sot.discount, sot.totalAmountDiscount, sot.description,
                sot.companyId, sot.createDate, sot.createBy, sot.modifiedDate, sot.updateBy, sot.version, sot.status
            )
            FROM SoTransaction sot
            JOIN SoHeader soh ON sot.soHeaderId = soh.id
            WHERE sot.companyId = :companyId
              AND (sot.soHeaderId = :soHeaderId)
              AND (-1 IN :ignoreIds OR sot.id NOT IN :ignoreIds)
              AND (-1 = :status OR sot.status = :status)
            """)
    Stream<SoTransactionDTO> getSoTransactionDTOsBy(
            @Param("companyId") Long companyId,
            @Param("soHeaderId") Long soHeaderId,
            @Param("ignoreIds") Set<Long> ignoreIds
    );

    @Query("""
                SELECT COALESCE(SUM(sot.totalAmount), 0), COALESCE(SUM(sot.discount), 0)
                FROM SoTransaction sot
                WHERE sot.companyId = :cid
                  AND sot.soHeaderId = :headerId
                  AND (:ignoreIds IS NULL OR sot.id NOT IN :ignoreIds)
            """)
    Object[] getTotalAndDiscount(@Param("cid") Long cid,
                                 @Param("headerId") Long headerId,
                                 @Param("ignoreIds") Set<Long> ignoreIds);

}
