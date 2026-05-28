package com.xdp.condition.sdk.repository;

import com.xdp.condition.sdk.model.PriceRuleItem;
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
public interface PriceRuleItemRepo extends JpaRepository<PriceRuleItem, Long> {

    @Query("""
            SELECT i
            FROM PriceRuleItem i
            WHERE i.companyId = :cid
              AND i.priceRuleId = :priceRuleId
              AND (:status = -1 OR i.status = :status)
              AND (:applyType = '#' OR i.applyType = :applyType)
              AND (:itemGroup = '#' OR i.itemGroup = :itemGroup)
              AND (:itemPriceId = 1 OR i.itemPriceId = :itemPriceId)
              AND (
                    :keyword IS NULL
                    OR LOWER(CONCAT(
                        COALESCE(i.applyType, ''),
                        COALESCE(i.itemGroup, ''),
                        COALESCE(i.priceType, ''),
                        COALESCE(i.description, '')
                    )) LIKE LOWER(CONCAT('%', :keyword, '%'))
              )
            ORDER BY i.priority DESC, i.id DESC
            """)
    Page<PriceRuleItem> search(
            @Param("cid") Long cid,
            @Param("priceRuleId") Long priceRuleId,
            @Param("keyword") String keyword,
            @Param("applyType") String applyType,
            @Param("itemGroup") String itemGroup,
            @Param("itemPriceId") Long itemPriceId,
            @Param("status") Integer status,
            Pageable pageable
    );

    Optional<PriceRuleItem> findByCompanyIdAndId(Long companyId, Long id);

    List<PriceRuleItem> findByCompanyIdAndPriceRuleIdAndStatusOrderByPriorityDesc(
            Long companyId, Long priceRuleId, Integer status
    );

    List<PriceRuleItem> findByCompanyIdAndPriceRuleIdInAndStatusOrderByPriorityDesc(
            Long companyId,
            Collection<Long> priceRuleIds,
            Integer status
    );

    void deleteByCompanyIdAndPriceRuleId(Long companyId, Long priceRuleId);

}