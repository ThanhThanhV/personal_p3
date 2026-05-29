package com.xdp.condition.sdk.repository;

import com.xdp.condition.sdk.model.DiscountRuleLine;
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
public interface DiscountRuleLineRepo extends JpaRepository<DiscountRuleLine, Long> {

    @Query("""
            SELECT i
            FROM DiscountRuleLine i
            WHERE i.companyId = :cid
              AND i.discountRuleId = :discountRuleId
              AND (:status = -1 OR i.status = :status)
              AND (:applyType = '#' OR i.applyType = :applyType)
              AND (:itemGroupCode = '#' OR i.itemGroupCode = :itemGroupCode)
              AND (
                    :keyword = '#'
                    OR LOWER(CONCAT(
                        COALESCE(i.applyType, ''),
                        COALESCE(i.itemGroupCode, ''),
                        COALESCE(i.discountType, ''),
                        COALESCE(i.description, '')
                    )) LIKE LOWER(CONCAT('%', :keyword, '%'))
              )
            ORDER BY i.priority DESC, i.id DESC
            """)
    Page<DiscountRuleLine> search(
            @Param("cid") Long cid,
            @Param("discountRuleId") Long discountRuleId,
            @Param("keyword") String keyword,
            @Param("applyType") String applyType,
            @Param("itemGroupCode") String itemGroupCode,
            @Param("status") Integer status,
            Pageable pageable
    );

    Optional<DiscountRuleLine> findByCompanyIdAndId(Long companyId, Long id);

    List<DiscountRuleLine> findByCompanyIdAndDiscountRuleIdAndStatusOrderByPriorityDesc(
            Long companyId, Long discountRuleId, Integer status
    );

    List<DiscountRuleLine> findByCompanyIdAndDiscountRuleIdInAndStatusOrderByPriorityDesc(
            Long companyId,
            Collection<Long> discountRuleIds,
            Integer status
    );

    void deleteByCompanyIdAndDiscountRuleId(Long companyId, Long discountRuleId);

}