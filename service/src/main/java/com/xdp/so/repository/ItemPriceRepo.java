package com.xdp.so.repository;

import com.xdp.scm_so.sdk.dto.ItemPriceDTO;
import com.xdp.so.model.ItemPrice;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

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
                                      @Param("fromDate") Date fromDate,
                                      @Param("toDate") Date toDate,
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
                            @Param("date") Date date);

//    @Transactional(readOnly = true)
//    @Query(value = "select new com.xdp.scm_so.sdk.dto.ItemPriceDTO(i.id,i.itemCode,i.currency,i.price) " +
//            "from ItemPrice i " +
//            "where i.id in :itemPriceId and i.status = 1")
//    Stream<ItemPriceDTO> streamByItemPriceId(@Param("itemPriceId") Set<Long> itemPriceId);
//
//    @Transactional(readOnly = true)
//    @Query(value = "select new com.xdp.scm_so.sdk.dto.ItemPriceDTO(i.id,i.itemCode,i.currency,i.price) " +
//            "from ItemPrice i " +
//            "where i.id in :itemPriceId and i.status = 1")
//    List<ItemPriceDTO> getListByItemPriceId(@Param("itemPriceId") Set<Long> itemPriceId);
//
//    @Transactional(readOnly = true)
//    @Query(value = "select new com.xdp.scm_so.sdk.dto.ItemPriceDTO(i.id,i.itemCode,i.currency,i.price) " +
//            "from ItemPrice i " +
//            "where i.companyId = :cid " +
//            "and (i.type = 'fix' or (i.fromDate <= :toDate and (i.toDate is null or i.toDate >= :fromDate))) " +
//            "and i.status = 1")
//    Stream<ItemPriceDTO> streamByCompanyIdAndDateFromTo(@Param("cid") Long cid,
//                                                        @Param("fromDate") Date fromDate,
//                                                        @Param("toDate") Date toDate);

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
                                           @Param("fromDate") Date fromDate,
                                           @Param("toDate") Date toDate,
                                           @Param("currency") String currency);
}
