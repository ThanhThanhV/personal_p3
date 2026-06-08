package com.xdp.condition.sdk.repository;

import com.xdp.condition.sdk.model.BusinessRuleCondition;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.stream.Stream;

@Repository
public interface BusinessRuleConditionRepo extends JpaRepository<BusinessRuleCondition, Long> {

    void deleteByCompanyIdAndRefTypeAndRefId(Long companyId, String refType, Long refId);

    List<BusinessRuleCondition> findByCompanyIdAndRefTypeAndRefIdAndStatusOrderByDepthAscIdAsc(
            Long companyId, String refType, Long refId, Integer status
    );

    @Query("""
            SELECT c
            FROM BusinessRuleCondition c
            WHERE c.companyId = :cid
              AND c.refType = :refType
              AND c.refId = :refId
              AND c.status = 1
              AND c.itemType = 'condition'
            ORDER BY c.depth ASC, c.id ASC
            """)
    Stream<BusinessRuleCondition> findActiveConditions(
            @Param("cid") Long cid,
            @Param("refType") String refType,
            @Param("refId") Long refId
    );

    @Query("""
            SELECT c
            FROM BusinessRuleCondition c
            WHERE c.companyId = :cid
              AND c.refType = :refType
              AND c.refId IN :refIds
              AND c.status = 1
              AND c.itemType = 'condition'
              AND c.sourceApplication IS NOT NULL
              AND c.sourceType IS NOT NULL
              AND c.sourceCode IS NOT NULL
            ORDER BY c.refId ASC, c.depth ASC, c.id ASC
            """)
    List<BusinessRuleCondition> findUsedConditionsByRefs(
            @Param("cid") Long cid,
            @Param("refType") String refType,
            @Param("refIds") Collection<Long> refIds
    );

    @Query("""
            SELECT c
            FROM BusinessRuleCondition c
            WHERE c.companyId = :cid
              AND c.refType = :refType
              AND c.refId IN :refIds
              AND c.status = 1
              AND c.itemType = 'condition'
              AND c.sourceApplication IS NOT NULL
              AND c.sourceType IS NOT NULL
              AND c.sourceCode IS NOT NULL
            ORDER BY c.refId ASC, c.depth ASC, c.id ASC
            """)
    Stream<BusinessRuleCondition> findUsedConditionKeysByRefs(
            @Param("cid") Long cid,
            @Param("refType") String refType,
            @Param("refIds") Collection<Long> refIds
    );

    @Query("""
            SELECT c
            FROM BusinessRuleCondition c
            WHERE c.companyId = :companyId
              AND c.refType = :refType
              AND c.refId IN :refIds
              AND c.status = 1
              AND c.itemType = 'condition'
            ORDER BY c.refId ASC, c.depth ASC, c.id ASC
            """)
    List<BusinessRuleCondition> findActiveConditionsByRefs(
            @Param("companyId") Long companyId,
            @Param("refType") String refType,
            @Param("refIds") Collection<Long> refIds
    );

}