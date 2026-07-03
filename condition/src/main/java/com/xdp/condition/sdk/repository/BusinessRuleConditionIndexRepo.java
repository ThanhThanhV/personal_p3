package com.xdp.condition.sdk.repository;

import com.xdp.condition.sdk.dto.projection.RuleCandidateProjection;
import com.xdp.condition.sdk.model.BusinessRuleConditionIndex;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface BusinessRuleConditionIndexRepo extends JpaRepository<BusinessRuleConditionIndex, Long> {

    void deleteByCompanyIdAndRefTypeAndRefId(Long companyId, String refType, Long refId);

    List<BusinessRuleConditionIndex> findByCompanyIdAndRefTypeAndRefIdAndStatus(
            Long companyId, String refType, Long refId, Integer status
    );

    @Query(value = """
            SELECT
                i.ref_id AS refId,
                COUNT(DISTINCT i.field_key) AS matchedCount
            FROM {h-schema}business_rule_condition_index i
            WHERE i.company_id = :cid
              AND i.ref_type = :refType
              AND i.status = 1
              AND i.source_code IN (:fieldCodes)
              AND (
                    i.value_text IS NULL
                    OR i.value_text IN (:fieldValues)
              )
            GROUP BY i.ref_id
            ORDER BY COUNT(DISTINCT i.field_key) DESC
            """, nativeQuery = true)
    List<RuleCandidateProjection> findCandidatesByTextFields(
            @Param("cid") Long cid,
            @Param("refType") String refType,
            @Param("fieldCodes") Collection<String> fieldCodes,
            @Param("fieldValues") Collection<String> fieldValues
    );

}