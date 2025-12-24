package com.xdp.so.repository.condition;

import com.xdp.so.model.condition.RuleCondition;
import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface RuleConditionRepo extends JpaRepository<RuleCondition, Long> {


    @Transactional
    @Modifying
    @Query(value = "delete from RuleCondition " +
            "where companyId = :cid and promotionRuleId = :promotionRuleId")
    void deleteByPromotionRuleId(@Param("cid") Long cid, @Param("promotionRuleId") Long promotionRuleId);
}
