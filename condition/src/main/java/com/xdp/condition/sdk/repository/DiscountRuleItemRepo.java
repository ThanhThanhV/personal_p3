package com.xdp.condition.sdk.repository;

import com.xdp.condition.sdk.model.DiscountRuleItem;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface DiscountRuleItemRepo extends JpaRepository<DiscountRuleItem, Long> {

    @Query("""
            SELECT i
            FROM DiscountRuleItem i
            WHERE i.companyId = :cid
              AND i.discountRuleId = :discountRuleId
              AND (:status = -1 OR i.status = :status)
              AND (:applyType = '#' OR i.applyType = :applyType)
              AND (:itemGroup = '#' OR i.itemGroup = :itemGroup)
              AND (:itemPriceId = -1L OR i.itemPriceId = :itemPriceId)
              AND (
                    :keyword IS NULL
                    OR LOWER(CONCAT(
                        COALESCE(i.applyType, ''),
                        COALESCE(i.itemGroup, ''),
                        COALESCE(i.discountType, ''),
                        COALESCE(i.description, '')
                    )) LIKE LOWER(CONCAT('%', :keyword, '%'))
              )
            ORDER BY i.priority DESC, i.id DESC
            """)
    Page<DiscountRuleItem> search(
            @Param("cid") Long cid,
            @Param("discountRuleId") Long discountRuleId,
            @Param("keyword") String keyword,
            @Param("applyType") String applyType,
            @Param("itemGroup") String itemGroup,
            @Param("itemPriceId") Long itemPriceId,
            @Param("status") Integer status,
            Pageable pageable
    );

    Optional<DiscountRuleItem> findByCompanyIdAndId(Long companyId, Long id);

    List<DiscountRuleItem> findByCompanyIdAndDiscountRuleIdAndStatusOrderByPriorityDesc(
            Long companyId, Long discountRuleId, Integer status
    );

    List<DiscountRuleItem> findByCompanyIdAndDiscountRuleIdInAndStatusOrderByPriorityDesc(
            Long companyId,
            Collection<Long> discountRuleIds,
            Integer status
    );

    void deleteByCompanyIdAndDiscountRuleId(Long companyId, Long discountRuleId);

}