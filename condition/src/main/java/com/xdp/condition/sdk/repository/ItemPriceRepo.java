package com.xdp.condition.sdk.repository;

import com.xdp.scm_so.sdk.dto.ItemPriceDTO;
import com.xdp.condition.sdk.model.ItemPrice;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.*;

@Repository
public interface ItemPriceRepo extends JpaRepository<ItemPrice, Long> {

    Optional<ItemPrice> findByCompanyIdAndId(Long cid, Long id);

    @Query(value = "select exists (select 1 " +
            "from ItemPrice i " +
            "where i.companyId = :cid " +
            "and i.itemId = :itemId " +
            "and i.id != :id)")
    boolean checkExistItemPriceFix(@Param("cid") Long cid,
                                   @Param("itemId") Long itemId,
                                   @Param("id") Long id);

    @Query(value = """
            select exists (select 1
                           from {h-schema}item_price i
                           where i.company_id = :cid
                             and i.item_id = :itemId
                             and i.id != :id
                             and i.currency = :currency
                             and (i.type = 'fix'
                               or (i.from_date <= coalesce(:toDate, i.from_date)
                                   and (i.to_date >= coalesce(:fromDate, i.to_date) or i.to_date is null))))
            """, nativeQuery = true)
    boolean checkExistItemPricePeriod(@Param("cid") Long cid,
                                      @Param("itemId") Long itemId,
                                      @Param("id") Long id,
                                      @Param("fromDate") Instant fromDate,
                                      @Param("toDate") Instant toDate,
                                      @Param("currency") String currency);

    @Query(value = "select i " +
            "from ItemPrice i " +
            "where i.companyId = :cid " +
            "and (i.itemId in :itemIds or -1 in:itemIds) " +
            "and (i.type = :type or :type = '#') " +
            "and (i.currency = :currency or :currency = '#')")
    Page<ItemPrice> search(@Param("cid") Long cid,
                           @Param("itemIds") List<Long> itemIds,
                           @Param("type") String type,
                           @Param("currency") String currency,
                           Pageable pageable);

    @Query(value = "select i " +
            "from ItemPrice i " +
            "where i.companyId = :cid " +
            "and (i.itemId in :itemIds or -1 in :itemIds) " +
            "and (i.type = :type or :type = '#') " +
            "and (i.type = 'fix' " +
            "or (:date is null or (i.fromDate <= :date and (i.toDate is null or i.toDate >= :date))))")
    List<ItemPrice> getList(@Param("cid") Long cid,
                            @Param("itemIds") List<Long> itemIds,
                            @Param("type") String type,
                            @Param("date") Instant date);

    @Query(value = "select new com.xdp.scm_so.sdk.dto.ItemPriceDTO(i.id,i.itemCode,i.currency,i.price,i.toDate,i.fromDate) " +
            "from ItemPrice i " +
            "where i.companyId = :cid " +
            "and (i.itemCode in :itemCodes) " +
            "and (i.type = 'fix' " +
            "and i.currency = :currency " +
            "or (i.fromDate <= :date and (i.toDate is null or i.toDate >= :date)))")
    List<ItemPriceDTO> getListByItemCodes(@Param("cid") Long cid,
                                          @Param("itemCodes") Collection<String> itemCodes,
                                          @Param("currency") String currency,
                                          @Param("date") Instant date);

    @Query(value = """
            select new com.xdp.scm_so.sdk.dto.ItemPriceDTO(i.id,i.itemCode,i.currency,i.price,i.toDate,i.fromDate)
            from ItemPrice i
            where i.companyId = :cid
            and (i.type = :type or :type = '#')
            and (i.type = 'fix' or (i.fromDate <= coalesce(:toDate,i.fromDate) and (i.toDate is null or i.toDate >= :fromDate)))
            and (i.currency = :currency or :currency = '#')
            """)
    List<ItemPriceDTO> getForPromotionRule(@Param("cid") Long cid,
                                           @Param("type") String type,
                                           @Param("fromDate") Instant fromDate,
                                           @Param("toDate") Instant toDate,
                                           @Param("currency") String currency);

    @Query("""
            SELECT p
            FROM ItemPrice p
            WHERE p.companyId = :cid
              AND p.status = 1
              AND (:itemId IS NULL OR p.itemId = :itemId)
              AND (:itemCode IS NULL OR p.itemCode = :itemCode)
              AND (:currency IS NULL OR p.currency = :currency)
              AND p.fromDate <= :documentDate
              AND (p.toDate IS NULL OR p.toDate >= :documentDate)
            ORDER BY
                CASE WHEN p.type = 'fix' THEN 1 ELSE 2 END,
                p.fromDate DESC,
                p.id DESC
            """)
    List<ItemPrice> findActivePrice(
            @Param("cid") Long cid,
            @Param("itemId") Long itemId,
            @Param("itemCode") String itemCode,
            @Param("currency") String currency,
            @Param("documentDate") Instant documentDate
    );

}
