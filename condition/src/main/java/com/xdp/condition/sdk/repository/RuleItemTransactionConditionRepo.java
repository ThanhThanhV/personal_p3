package com.xdp.condition.sdk.repository;

import com.xdp.condition.sdk.model.RuleItemTransactionCondition;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

@Repository
public interface RuleItemTransactionConditionRepo extends JpaRepository<RuleItemTransactionCondition, Long> {

    Optional<RuleItemTransactionCondition> findByCompanyIdAndId(
            Long companyId,
            Long id
    );

    void deleteByCompanyIdAndRefTypeAndRefId(Long companyId, String refType, Long refId);

    List<RuleItemTransactionCondition> findByCompanyIdAndRefTypeAndRefIdAndStatusOrderByPriorityDescFromValueDesc(
            Long companyId,
            String refType,
            Long refId,
            Integer status
    );

    Stream<RuleItemTransactionCondition> findByCompanyIdAndRefTypeAndRefIdInAndStatusOrderByRefIdAscPriorityDescFromValueDesc(
            Long companyId,
            String refType,
            Collection<Long> refIds,
            Integer status
    );

    @Query("""
            SELECT r
            FROM RuleItemTransactionCondition r
            WHERE r.companyId = :cid
              AND r.refType = :refType
              AND r.refId = :refId
              AND r.status = 1
              AND r.conditionType = :conditionType
              AND r.fromValue <= :actualValue
              AND (r.toValue IS NULL OR r.toValue >= :actualValue)
            ORDER BY r.priority DESC, r.fromValue DESC
            """)
    List<RuleItemTransactionCondition> findMatched(
            @Param("cid") Long cid,
            @Param("refType") String refType,
            @Param("refId") Long refId,
            @Param("conditionType") String conditionType,
            @Param("actualValue") BigDecimal actualValue
    );

}