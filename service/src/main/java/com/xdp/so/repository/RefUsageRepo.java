package com.xdp.so.repository;

import com.xdp.lib.repo.BaseRepo;
import com.xdp.so.dto.RefUsageDTO;
import com.xdp.so.dto.projection.InventoryUsageSummary;
import com.xdp.so.model.RefUsage;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

@Repository
public interface RefUsageRepo extends BaseRepo<RefUsage, Long> {

    /** ref_usage SO → DO còn hiệu lực của các dòng SO, kèm SL dòng DO (dòng DO status <> 0) - nhu cầu MRP. */
    @Query("""
            SELECT NEW com.xdp.so.dto.projection.SoDoUsageLine(
                ru.sourceTransId, ru.targetTransId, ru.targetCode, ru.quantity, dot.quantity
            )
            FROM RefUsage ru
            JOIN DoTransaction dot ON dot.companyId = ru.companyId AND dot.id = ru.targetTransId
            WHERE ru.companyId = :cid AND ru.sourceType = 'SO' AND ru.targetType = 'DO' AND ru.status = 1
              AND ru.sourceTransId IN :soTransactionIds
              AND dot.status <> 0
            """)
    List<com.xdp.so.dto.projection.SoDoUsageLine> findSoDoUsages(
            @Param("cid") Long cid,
            @Param("soTransactionIds") Set<Long> soTransactionIds
    );

    /** Lượng đã xuất của DO trong đơn vị nguồn; một dòng tổng hợp cho mỗi DO transaction, không nhân theo GI. */
    @Query("""
            SELECT NEW com.xdp.so.dto.projection.InventoryUsageSummary(ru.sourceTransId, SUM(ru.quantity))
            FROM RefUsage ru
            JOIN DoTransaction source ON source.companyId = ru.companyId
                AND source.id = ru.sourceTransId AND source.headerCode = ru.sourceCode
            WHERE ru.companyId = :cid AND ru.sourceType = 'DO' AND ru.targetType = 'INV-GI'
              AND ru.sourceTransId IN :ids AND ru.status = 1
              AND ru.sourceCode IN :sourceCodes
            GROUP BY ru.sourceTransId
            """)
    Stream<InventoryUsageSummary> sumDoGiUsage(
            @Param("cid") Long cid,
            @Param("ids") Set<Long> ids,
            @Param("sourceCodes") Set<String> sourceCodes
    );

    /** Lượng đã lập hóa đơn của DO trong đơn vị nguồn; một dòng tổng hợp cho mỗi DO transaction. */
    @Query("""
            SELECT NEW com.xdp.so.dto.projection.InventoryUsageSummary(ru.sourceTransId, SUM(ru.quantity))
            FROM RefUsage ru
            JOIN DoTransaction source ON source.companyId = ru.companyId
                AND source.id = ru.sourceTransId AND source.headerCode = ru.sourceCode
            WHERE ru.companyId = :cid AND ru.sourceType = 'DO' AND ru.targetType = 'AR-INVOICE'
              AND ru.sourceTransId IN :ids AND ru.status = 1
              AND ru.sourceCode IN :sourceCodes
            GROUP BY ru.sourceTransId
            """)
    Stream<InventoryUsageSummary> sumDoInvoiceUsage(
            @Param("cid") Long cid,
            @Param("ids") Set<Long> ids,
            @Param("sourceCodes") Set<String> sourceCodes
    );

    /** Danh sách usage DO -> AR-INVOICE theo DO transIds và mã các Hóa đơn đích */
    @Query("""
            SELECT ru FROM RefUsage ru
            WHERE ru.companyId = :cid AND ru.sourceType = 'DO' AND ru.targetType = 'AR-INVOICE'
              AND ru.status = 1
              AND ru.sourceTransId IN :sourceTransIds
              AND ru.targetCode IN :targetCodes
            """)
    Stream<RefUsage> streamDoInvoiceUsagesByTargets(
            @Param("cid") Long cid,
            @Param("sourceTransIds") Set<Long> sourceTransIds,
            @Param("targetCodes") Set<String> targetCodes
    );

    /** Toàn bộ usage DO -> AR-INVOICE đang active của các dòng DO này */
    @Query("""
            SELECT ru FROM RefUsage ru
            WHERE ru.companyId = :cid AND ru.sourceType = 'DO' AND ru.targetType = 'AR-INVOICE'
              AND ru.status = 1
              AND ru.sourceTransId IN :sourceTransIds
            """)
    Stream<RefUsage> streamActiveDoInvoiceUsages(
            @Param("cid") Long cid,
            @Param("sourceTransIds") Set<Long> sourceTransIds
    );

    /** Lấy danh sách ánh xạ mã DO -> mã Hóa đơn bán hàng đang active */
    @Query("""
            SELECT DISTINCT NEW com.xdp.so.dto.projection.DoInvoiceReference(ru.sourceCode, ru.targetCode)
            FROM RefUsage ru
            WHERE ru.companyId = :cid
              AND ru.sourceType = 'DO'
              AND ru.targetType = 'AR-INVOICE'
              AND ru.status = 1
              AND ru.sourceCode IN :doCodes
            """)
    List<com.xdp.so.dto.projection.DoInvoiceReference> findDoInvoiceReferences(
            @Param("cid") Long cid,
            @Param("doCodes") Set<String> doCodes
    );

    /** Cột nguồn giữ nguyên để tận dụng index company/type/code/transaction; không CONCAT khóa trong WHERE. */
    @Query("""
            SELECT ru FROM RefUsage ru
            JOIN DoTransaction source ON source.companyId = ru.companyId
                AND source.id = ru.sourceTransId AND source.headerCode = ru.sourceCode
            WHERE ru.companyId = :cid AND ru.status = 1
              AND ru.sourceType = 'DO' AND ru.targetType = 'INV-GI'
              AND ru.sourceCode IN :sourceCodes AND ru.sourceTransId IN :sourceIds
            """)
    Stream<RefUsage> streamDoGiUsagesBySources(
            @Param("cid") Long cid,
            @Param("sourceCodes") Set<String> sourceCodes,
            @Param("sourceIds") Set<Long> sourceIds
    );

    /** Hoàn usage chỉ nạp các GI đích trong batch; vòng tính vẫn đối chiếu đủ business key, không dùng cặp chéo. */
    @Query("""
            SELECT ru FROM RefUsage ru
            JOIN DoTransaction source ON source.companyId = ru.companyId
                AND source.id = ru.sourceTransId AND source.headerCode = ru.sourceCode
            WHERE ru.companyId = :cid AND ru.status = 1
              AND ru.sourceType = 'DO' AND ru.targetType = 'INV-GI'
              AND ru.sourceCode IN :sourceCodes AND ru.sourceTransId IN :sourceIds
              AND ru.targetCode IN :targetCodes AND ru.targetTransId IN :targetIds
            """)
    Stream<RefUsage> streamDoGiUsagesByTargets(
            @Param("cid") Long cid,
            @Param("sourceCodes") Set<String> sourceCodes,
            @Param("sourceIds") Set<Long> sourceIds,
            @Param("targetCodes") Set<String> targetCodes,
            @Param("targetIds") Set<Long> targetIds
    );

    @Query("""
            SELECT NEW com.xdp.so.dto.RefUsageDTO(
                ru.id, ru.sourceType, ru.sourceCode, ru.sourceTransId, ru.targetType, ru.targetCode, ru.targetTransId,
                ru.quantity, ru.unit, ru.baseQuantity, ru.baseUnit, ru.status
            )
            FROM RefUsage ru
            WHERE ru.companyId = :companyId
              AND (
                    LOWER(CONCAT(COALESCE(ru.sourceType, ''), COALESCE(ru.targetType, '')))
                    LIKE CONCAT('%', LOWER(:keyword), '%')
                    OR :keyword = '#'
                  )
              AND ('#' = :sourceType OR ru.sourceType = :sourceType)
              AND ('#' = :sourceCode OR ru.sourceCode = :sourceCode)
              AND (-1 = :sourceTransId OR ru.sourceTransId = :sourceTransId)
              AND ('#' = :targetType OR ru.targetType = :targetType)
              AND ('#' = :targetCode OR ru.targetCode = :targetCode)
              AND (-1 = :targetTransId OR ru.targetTransId = :targetTransId)
            """)
    Stream<RefUsageDTO> getListBy(
            @Param("companyId") Long companyId,
            @Param("keyword") String keyword,
            @Param("sourceType") String sourceType,
            @Param("sourceCode") String sourceCode,
            @Param("sourceTransId") Long sourceTransId,
            @Param("targetType") String targetType,
            @Param("targetCode") String targetCode,
            @Param("targetTransId") Long targetTransId
    );

    @Query("""
            SELECT NEW com.xdp.so.dto.RefUsageDTO(
                ru.id, ru.sourceType, ru.sourceCode, ru.sourceTransId, ru.targetType, ru.targetCode, ru.targetTransId,
                ru.quantity, ru.unit, ru.baseQuantity, ru.baseUnit, ru.status
            )
            FROM RefUsage ru
            WHERE ru.companyId = :companyId
              AND ('#' = :sourceType OR ru.sourceType = :sourceType)
              AND (-1 IN :sourceTransIds OR ru.sourceTransId IN :sourceTransIds)
              AND ('#' = :targetType OR ru.targetType = :targetType)
            """)
    Stream<RefUsageDTO> getListBy(
            @Param("companyId") Long companyId,
            @Param("sourceType") String sourceType,
            @Param("sourceTransIds") Set<Long> sourceTransIds,
            @Param("targetType") String targetType
    );

    @Query("""
                SELECT ru
                FROM RefUsage ru
                WHERE ru.companyId = :cid
                    AND ru.status = 1
                    AND CONCAT(ru.sourceType, '#', ru.sourceCode, '#', ru.sourceTransId, '#', ru.targetType) IN :keys
            """)
    Stream<RefUsage> findByUsedSources(
            @Param("cid") Long cid, @Param("keys") Set<String> keys
    );

    @Query("""
                SELECT ru
                FROM RefUsage ru
                WHERE ru.companyId = :cid
                    AND ru.status = 1
                    AND CONCAT(
                            ru.sourceType, '#', ru.sourceCode, '#', ru.sourceTransId, '#',
                            ru.targetType, '#', ru.targetCode, '#', ru.targetTransId
                      ) IN (:keys)
            """)
    Stream<RefUsage> findExistingUsageKeys(
            @Param("cid") Long cid, @Param("keys") Set<String> keys
    );

}
