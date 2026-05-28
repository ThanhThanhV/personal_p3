package com.xdp.condition.sdk.repository;

import com.xdp.condition.sdk.dto.RuleConditionDTO;
import com.xdp.condition.sdk.model.RuleCondition;
import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Deprecated
@Repository
public interface RuleConditionRepo extends JpaRepository<RuleCondition, Long> {

    List<RuleCondition> findByCompanyIdAndIdIn(Long cid, List<Long> ids);


    @Transactional
    @Modifying
    @Query(value = "delete from RuleCondition " +
            "where companyId = :cid and promotionRuleId = :promotionRuleId")
    void deleteByPromotionRuleId(@Param("cid") Long cid, @Param("promotionRuleId") Long promotionRuleId);

    @Query(value = """
            select new com.xdp.condition.sdk.dto.RuleConditionDTO(r.id, r.parentId, r.promotionRuleId, r.itemType, r.sourceApplication,
                                                               r.sourceType, r.sourceCode, r.fieldKey, r.operator, r.valueKey, r.valueType,
                                                               r.value, r.includeChildren, r.isMultiple, r.score, r.expression, r.depth,r.required)
            from RuleCondition r
            where r.promotionRuleId in (select distinct rc.promotionRuleId
                                        from RuleCondition rc
                                        inner join PromotionRule pr on pr.id = rc.promotionRuleId
                                        where rc.companyId = :cid
                                        and rc.fieldKey in :fieldKeys
                                        and pr.fromDate <= current_timestamp
                                        and (pr.toDate is null or pr.toDate >= current_timestamp))
            """)
    List<RuleConditionDTO> getByFieldKey(@Param("cid")Long cid,
                                         @Param("fieldKeys") Collection<String> fieldKeys);
}
