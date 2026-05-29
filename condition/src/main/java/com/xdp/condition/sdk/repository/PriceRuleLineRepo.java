package com.xdp.condition.sdk.repository;

import com.xdp.condition.sdk.model.PriceRuleLine;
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
public interface PriceRuleLineRepo extends JpaRepository<PriceRuleLine, Long> {

    @Query("""
            SELECT i
            FROM PriceRuleLine i
            WHERE i.companyId = :cid
              AND i.priceRuleId = :priceRuleId
              AND (:status = -1 OR i.status = :status)
              AND (:applyType = '#' OR i.applyType = :applyType)
              AND (:itemGroupCode = '#' OR i.itemGroupCode = :itemGroupCode)
              AND (
                    :keyword = '#'
                    OR LOWER(CONCAT(
                        COALESCE(i.applyType, ''),
                        COALESCE(i.itemGroupCode, ''),
                        COALESCE(i.priceType, ''),
                        COALESCE(i.description, '')
                    )) LIKE LOWER(CONCAT('%', :keyword, '%'))
              )
            ORDER BY i.priority DESC, i.id DESC
            """)
    Page<PriceRuleLine> search(
            @Param("cid") Long cid,
            @Param("priceRuleId") Long priceRuleId,
            @Param("keyword") String keyword,
            @Param("applyType") String applyType,
            @Param("itemGroupCode") String itemGroupCode,
            @Param("status") Integer status,
            Pageable pageable
    );

    Optional<PriceRuleLine> findByCompanyIdAndId(Long companyId, Long id);

    List<PriceRuleLine> findByCompanyIdAndPriceRuleIdAndStatusOrderByPriorityDesc(
            Long companyId, Long priceRuleId, Integer status
    );

    List<PriceRuleLine> findByCompanyIdAndPriceRuleIdInAndStatusOrderByPriorityDesc(
            Long companyId,
            Collection<Long> priceRuleIds,
            Integer status
    );

    void deleteByCompanyIdAndPriceRuleId(Long companyId, Long priceRuleId);

}