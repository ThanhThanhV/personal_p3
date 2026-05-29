package com.xdp.condition.sdk.repository;

import com.xdp.condition.sdk.model.RuleLineTier;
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
public interface RuleLineTierRepo extends JpaRepository<RuleLineTier, Long> {

    Optional<RuleLineTier> findByCompanyIdAndId(
            Long companyId,
            Long id
    );

    void deleteByCompanyIdAndRefTypeAndRefId(Long companyId, String refType, Long refId);

    List<RuleLineTier> findByCompanyIdAndRefTypeAndRefIdAndStatusOrderByPriorityDescFromValueDesc(
            Long companyId,
            String refType,
            Long refId,
            Integer status
    );

    Stream<RuleLineTier> findByCompanyIdAndRefTypeAndRefIdInAndStatusOrderByRefIdAscPriorityDescFromValueDesc(
            Long companyId,
            String refType,
            Collection<Long> refIds,
            Integer status
    );

    @Query("""
            SELECT r
            FROM RuleLineTier r
            WHERE r.companyId = :cid
              AND r.refType = :refType
              AND r.refId = :refId
              AND r.status = 1
              AND r.conditionType = :conditionType
              AND r.fromValue <= :actualValue
              AND (r.toValue IS NULL OR r.toValue >= :actualValue)
            ORDER BY r.priority DESC, r.fromValue DESC
            """)
    List<RuleLineTier> findMatched(
            @Param("cid") Long cid,
            @Param("refType") String refType,
            @Param("refId") Long refId,
            @Param("conditionType") String conditionType,
            @Param("actualValue") BigDecimal actualValue
    );

}