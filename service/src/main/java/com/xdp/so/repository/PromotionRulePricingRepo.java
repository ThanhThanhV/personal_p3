package com.xdp.so.repository;

import com.xdp.scm_so.sdk.dto.PromotionRulePricingDTO;
import com.xdp.so.model.PromotionRulePricing;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Deprecated
@Repository
public interface PromotionRulePricingRepo extends JpaRepository<PromotionRulePricing, Long> {

    Optional<PromotionRulePricing> findByCompanyIdAndId(Long companyId, Long id);

    @Query("select r " +
            "from PromotionRulePricing r " +
            "where r.companyId = :cid " +
            "and r.promotionRuleId = :promotionRuleId " +
            "and (r.type = :type or :type = '#') " +
            "and (r.discountType = :discountType or :discountType = '#')" +
            "and (r.status = :status or :status = -1)")
    List<PromotionRulePricing> getList(@Param("cid") Long cid,
                                       @Param("promotionRuleId") Long promotionRuleId,
                                       @Param("type") String type,
                                       @Param("discountType") String discountType,
                                       @Param("status") Integer status);

    @Query("select new com.xdp.scm_so.sdk.dto.PromotionRulePricingDTO(r.id,r.promotionRuleId,r.type,r.discountType,r.description,r.discountValue,r.itemGroup,r.itemPriceId," +
            "i.price,i.currency,i.fromDate,i.toDate,r.configs,i.itemCode) " +
            "from PromotionRulePricing r " +
            "left  join ItemPrice i on r.itemPriceId = i.id " +
            "where r.companyId = :cid " +
            "and r.promotionRuleId = :promotionRuleId " +
            "and (r.type = :type or :type = '#') " +
            "and (r.discountType = :discountType or :discountType = '#')" +
            "and (r.status = :status or :status = -1)")
    Page<PromotionRulePricingDTO> getPage(@Param("cid") Long cid,
                                          @Param("promotionRuleId") Long promotionRuleId,
                                          @Param("type") String type,
                                          @Param("discountType") String discountType,
                                          @Param("status") Integer status,
                                          Pageable pageable);

    @Query(value = """
            select exists (select 1
                            from PromotionRulePricing p
                            where p.companyId = :cid
                            and p.promotionRuleId = :promotionRuleId
                            and p.type = 'all'
                            and p.id != :id
                            and p.status = 1)
            """)
    boolean existsByCompanyIdAndPromotionRuleIdAndTypeAll(@Param("cid") Long companyId,
                                                          @Param("promotionRuleId") Long promotionRuleId,
                                                          @Param("id") Long id);

    @Query(value = """
            select exists (select 1
                            from PromotionRulePricing p
                            where p.companyId = :cid
                            and p.promotionRuleId = :promotionRuleId
                            and p.type = 'group'
                            and p.itemGroup = :itemGroup
                            and p.id != :id
                            and p.status = 1)
            """)
    boolean existsByCompanyIdAndPromotionRuleIdAndTypeGroup(@Param("cid") Long companyId,
                                                            @Param("promotionRuleId") Long promotionRuleId,
                                                            @Param("itemGroup") String itemGroup,
                                                            @Param("id") Long id);

    @Query(value = """
            select exists (select 1
                            from PromotionRulePricing p
                            where p.companyId = :cid
                            and p.promotionRuleId = :promotionRuleId
                            and p.type = 'item'
                            and p.itemPriceId = :itemPriceId
                            and p.id != :id
                            and p.status = 1)
            """)
        // Check existing item
    boolean existsByCompanyIdAndPromotionRuleIdAndTypeItem(@Param("cid") Long companyId,
                                                           @Param("promotionRuleId") Long promotionRuleId,
                                                           @Param("itemPriceId") Long itemPriceId,
                                                           @Param("id") Long id);

    @Query(value = """
            select new com.xdp.scm_so.sdk.dto.PromotionRulePricingDTO(
                p.promotionRuleId,
                p.type,
                p.discountType,
                p.discountValue,
                p.itemGroup,
                p.itemPriceId,
                p.priority,
                p.configs
            )
            from PromotionRulePricing p
            where p.companyId = :cid
            and p.promotionRuleId in :promotionRuleIds
            and (p.type = 'all'
            or (p.type = 'group' and p.itemGroup in :groupItems)
            or (p.type = 'item' and p.itemPriceId in :itemPriceId))
            """)
    List<PromotionRulePricingDTO> getByPromotionRuleId(
            @Param("cid") Long cid,
            @Param("promotionRuleIds") Collection<Long> promotionRuleIds,
            @Param("groupItems") Collection<String> groupItems,
            @Param("itemPriceId") Collection<Long> itemPriceId
    );
}
