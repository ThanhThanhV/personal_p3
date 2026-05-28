package com.xdp.condition.sdk.repository;

import com.xdp.condition.sdk.dto.PromotionRuleDTO;
import com.xdp.condition.sdk.model.PromotionRule;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Deprecated
@Repository
public interface PromotionRuleRepo extends JpaRepository<PromotionRule, Long> {

    List<PromotionRule> findByCompanyIdAndIdIn(Long companyId, List<Long> ids);

    Optional<PromotionRule> findByCompanyIdAndId(Long companyId, Long id);

    Optional<PromotionRule> findByCompanyIdAndCode(Long companyId, String code);

    @Query(name = "PromotionRule.search", nativeQuery = true)
    Page<PromotionRuleDTO> search(@Param("cid") Long cid,
                                  @Param("keyword") String keyword,
                                  @Param("status") Integer status,
                                  Pageable pageable);
}
