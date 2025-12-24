package com.xdp.so.repository.condition;

import com.xdp.scm_so.sdk.dto.PromotionRuleDTO;
import com.xdp.so.model.condition.PromotionRule;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PromotionRuleRepo extends JpaRepository<PromotionRule, Long> {

    Optional<PromotionRule> findByCompanyIdAndId(Long companyId, Long id);

    Optional<PromotionRule> findByCompanyIdAndCode(Long companyId, String code);

    @Query(name = "PromotionRule.search",nativeQuery = true)
    Page<PromotionRuleDTO> search(@Param("cid") Long cid,
                                  @Param("keyword") String keyword,
                                  @Param("status") Integer status,
                                  @Param("discountType") String discountType,
                                  Pageable pageable);
}
