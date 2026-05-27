package com.xdp.condition.sdk.repository;

import com.xdp.condition.sdk.model.RuleItemTransactionCondition;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface RuleItemTransactionConditionRepo extends JpaRepository<RuleItemTransactionCondition, Long> {

    void deleteByCompanyIdAndRefTypeAndRefId(Long companyId, String refType, Long refId);

    List<RuleItemTransactionCondition> findByCompanyIdAndRefTypeAndRefIdAndStatusOrderByPriorityDescFromValueDesc(
            Long companyId,
            String refType,
            Long refId,
            Integer status
    );

    @Query("""
            select r
            from RuleItemTransactionCondition r
            where r.companyId = :cid
              and r.refType = :refType
              and r.refId = :refId
              and r.conditionType = :conditionType
              and r.status = 1
              and r.fromValue <= :actualValue
              and (r.toValue is null or r.toValue >= :actualValue)
            order by r.priority desc, r.fromValue desc
            """)
    List<RuleItemTransactionCondition> findMatched(
            @Param("cid") Long cid,
            @Param("refType") String refType,
            @Param("refId") Long refId,
            @Param("conditionType") String conditionType,
            @Param("actualValue") BigDecimal actualValue
    );

}