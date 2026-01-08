package com.xdp.condition.sdk.repository;

import com.xdp.condition.sdk.model.RuleAction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RuleActionRepo extends JpaRepository<RuleAction, Long> {

    Optional<RuleAction> findByCompanyIdAndId(Long companyId, Long id);

    @Query("select r " +
            "from RuleAction r " +
            "where r.companyId = :cid " +
            "and r.promotionRuleId = :promotionRuleId " +
            "and (r.type = :type or :type = '#') " +
            "and (r.discountType = :discountType or :discountType = '#')")
    List<RuleAction> getList(@Param("cid") Long cid,
                             @Param("promotionRuleId") Long promotionRuleId,
                             @Param("type") String type,
                             @Param("discountType")String discountType);
}
