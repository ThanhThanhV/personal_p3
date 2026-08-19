package com.xdp.condition.sdk.repository;

import com.xdp.condition.sdk.model.ItemPrice;
import com.xdp.scm_so.sdk.dto.ItemPriceDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

@Repository
public interface ItemPriceRepo extends JpaRepository<ItemPrice, Long> {

    Optional<ItemPrice> findByCompanyIdAndId(Long cid, Long id);

    /** SAP push upsert key — itemCode + type + status. */
    Optional<ItemPrice> findFirstByCompanyIdAndItemCodeAndTypeAndStatus(
            Long companyId, String itemCode, String type, Integer status
    );

    Optional<ItemPrice> findFirstByCompanyIdAndItemCodeAndSourcePolicyIdAndStatus(
            Long companyId, String itemCode, Long sourcePolicyId, Integer status
    );

    Stream<ItemPrice> findByCompanyIdAndIdInAndStatus(
            Long companyId,
            Collection<Long> ids,
            Integer status
    );

    @Query("""
            SELECT EXISTS (
                SELECT 1
                FROM ItemPrice i
                WHERE i.companyId = :cid
                  AND i.itemCode = :itemCode
                  AND i.id <> :id
            )
            """)
    boolean checkExistItemPriceFix(
            @Param("cid") Long cid,
            @Param("itemCode") String itemCode,
            @Param("id") Long id
    );

    @Query(value = """
            SELECT EXISTS (
                SELECT 1
                FROM {h-schema}item_price i
                WHERE i.company_id = :cid
                  AND i.item_code = :itemCode
                  AND i.id <> :id
                  AND i.currency = :currency
                  AND (
                        i.type = 'fix'
                        OR (
                            i.from_date <= COALESCE(
                                CAST(:toDate AS TIMESTAMPTZ),
                                i.from_date
                            )
                            AND (
                                i.to_date IS NULL
                                OR i.to_date >= COALESCE(
                                    CAST(:fromDate AS TIMESTAMPTZ),
                                    i.to_date
                                )
                            )
                        )
                  )
            )
            """, nativeQuery = true)
    boolean checkExistItemPricePeriod(
            @Param("cid") Long cid,
            @Param("itemCode") String itemCode,
            @Param("id") Long id,
            @Param("fromDate") Instant fromDate,
            @Param("toDate") Instant toDate,
            @Param("currency") String currency
    );

    @Query("""
            SELECT i
            FROM ItemPrice i
            WHERE i.companyId = :cid
              AND (-1 IN :itemIds OR i.itemId IN :itemIds)
              AND (:type = '#' OR i.type = :type)
              AND (:currency = '#' OR i.currency = :currency)
              AND (:status = -1 OR i.status = :status)
              AND (:keyword = '#' OR i.itemCode LIKE :keyword)
            """)
    Page<ItemPrice> search(
            @Param("cid") Long cid,
            @Param("itemIds") List<Long> itemIds,
            @Param("type") String type,
            @Param("currency") String currency,
            @Param("status") Integer status,
            @Param("keyword") String keyword,
            Pageable pageable
    );

    @Query(value = """
            SELECT *
            FROM {h-schema}item_price i
            WHERE i.company_id = :cid
              AND (-1 IN (:itemIds) OR i.item_id IN (:itemIds))
              AND (:type = '#' OR i.type = :type)
              AND (
                    i.type = 'fix'
                    OR (
                        CAST(:date AS TIMESTAMPTZ) IS NULL
                        OR (
                            i.from_date <= CAST(:date AS TIMESTAMPTZ)
                            AND (
                                i.to_date IS NULL
                                OR i.to_date >= CAST(:date AS TIMESTAMPTZ)
                            )
                        )
                    )
              )
            """, nativeQuery = true)
    List<ItemPrice> getList(
            @Param("cid") Long cid,
            @Param("itemIds") List<Long> itemIds,
            @Param("type") String type,
            @Param("date") Instant date
    );

    @Query("""
            SELECT new com.xdp.scm_so.sdk.dto.ItemPriceDTO(
                i.id,
                i.itemCode,
                i.currency,
                i.price,
                i.toDate,
                i.fromDate
            )
            FROM ItemPrice i
            WHERE i.companyId = :cid
              AND i.itemCode IN :itemCodes
              AND (
                    (
                        i.type = 'fix'
                        AND i.currency = :currency
                    )
                    OR (
                        i.fromDate <= :date
                        AND (
                            i.toDate IS NULL
                            OR i.toDate >= :date
                        )
                    )
              )
            """)
    List<ItemPriceDTO> getListByItemCodes(
            @Param("cid") Long cid,
            @Param("itemCodes") Collection<String> itemCodes,
            @Param("currency") String currency,
            @Param("date") Instant date
    );

    @Query("""
            SELECT new com.xdp.scm_so.sdk.dto.ItemPriceDTO(
                i.id,
                i.itemCode,
                i.currency,
                i.price,
                i.toDate,
                i.fromDate
            )
            FROM ItemPrice i
            WHERE i.companyId = :cid
              AND (:type = '#' OR i.type = :type)
              AND (
                    i.type = 'fix'
                    OR (
                        i.fromDate <= COALESCE(:toDate, i.fromDate)
                        AND (
                            i.toDate IS NULL
                            OR i.toDate >= :fromDate
                        )
                    )
              )
              AND (:currency = '#' OR i.currency = :currency)
            """)
    List<ItemPriceDTO> getItemPrices(
            @Param("cid") Long cid,
            @Param("type") String type,
            @Param("fromDate") Instant fromDate,
            @Param("toDate") Instant toDate,
            @Param("currency") String currency
    );

    @Query("""
            SELECT p
            FROM ItemPrice p
            WHERE p.companyId = :cid
              AND p.itemCode = :itemCode
              AND p.currency = :currency
              AND p.status = 1
              AND (
                    p.type = 'fix'
                    OR (
                        p.type = 'period'
                        AND p.fromDate <= :now
                        AND (p.toDate IS NULL OR p.toDate >= :now)
                    )
                  )
            ORDER BY
                CASE WHEN p.type = 'period' THEN 1 ELSE 2 END,
                p.fromDate DESC NULLS LAST,
                p.id DESC
            """)
    Optional<ItemPrice> findActiveByItemCodeAndCurrency(
            @Param("cid") Long cid,
            @Param("itemCode") String itemCode,
            @Param("currency") String currency,
            @Param("now") Instant now
    );

    @Query("""
            SELECT p
            FROM ItemPrice p
            WHERE p.companyId = :cid
              AND p.status = 1
              AND ('#' IN :itemCodes OR p.itemCode IN :itemCodes)
              AND ('#' IN :currencies OR p.currency IN :currencies)
              AND (
                    p.type = 'fix'
                    OR (
                        p.type = 'period'
                        AND p.fromDate <= :documentDate
                        AND (p.toDate IS NULL OR p.toDate >= :documentDate)
                    )
                  )
            ORDER BY
                CASE
                    WHEN p.type = 'period' THEN 1
                    WHEN p.type = 'fix' THEN 2
                    ELSE 3
                END,
                p.fromDate DESC NULLS LAST,
                p.id DESC
            """)
    List<ItemPrice> findActivePrices(
            @Param("cid") Long cid,
            @Param("itemCodes") Collection<String> itemCodes,
            @Param("currencies") Collection<String> currencies,
            @Param("documentDate") Instant documentDate
    );

    @Query("""
            SELECT p
            FROM ItemPrice p
            WHERE p.companyId = :cid
              AND p.status = 1
              AND p.itemId IN :itemIds
              AND ('#' IN :currencies OR p.currency IN :currencies)
              AND (
                    p.type = 'fix'
                    OR (
                        p.type = 'period'
                        AND p.fromDate <= :documentDate
                        AND (p.toDate IS NULL OR p.toDate >= :documentDate)
                    )
                  )
            ORDER BY
                CASE
                    WHEN p.type = 'period' THEN 1
                    WHEN p.type = 'fix' THEN 2
                    ELSE 3
                END,
                p.fromDate DESC NULLS LAST,
                p.id DESC
            """)
    List<ItemPrice> findActivePricesByItemId(
            @Param("cid") Long cid,
            @Param("itemIds") Collection<Long> itemIds,
            @Param("currencies") Collection<String> currencies,
            @Param("documentDate") Instant documentDate
    );

}