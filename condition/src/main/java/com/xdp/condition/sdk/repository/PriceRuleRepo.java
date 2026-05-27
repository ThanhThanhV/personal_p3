package com.xdp.condition.sdk.repository;

import com.xdp.condition.sdk.dto.projection.RuleListProjection;
import com.xdp.condition.sdk.model.PriceRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;
import java.util.stream.Stream;

@Repository
public interface PriceRuleRepo extends JpaRepository<PriceRule, Long> {

    @Query(value = """
            WITH RECURSIVE RuleTree AS (
                SELECT
                    r.*,
                    TRUE AS matched
                FROM {h-schema}price_rule r
                WHERE r.company_id = :cid
                  AND (:status = -1 OR r.status = :status)
                  AND (:id = -1 OR r.id = :id)
                  AND (:parentId = -1 OR r.parent_id = :parentId)
            
                  AND (
                        :keyword = '#'
                        OR LOWER(CONCAT(
                            COALESCE(r.code, ''),
                            COALESCE(r.name, ''),
                            COALESCE(r.description, '')
                        ))
                        LIKE LOWER(CONCAT('%', CAST(:keyword AS text), '%'))
                  )
            
                  AND (
                        CAST(:fromDate AS timestamptz) IS NULL
                        OR r.to_date IS NULL
                        OR r.to_date >= CAST(:fromDate AS timestamptz)
                  )
                  AND (
                        CAST(:toDate AS timestamptz) IS NULL
                        OR r.from_date <= CAST(:toDate AS timestamptz)
                  )
            
                UNION ALL
            
                SELECT
                    p.*,
                    FALSE AS matched
                FROM {h-schema}price_rule p
                INNER JOIN RuleTree ct ON ct.parent_id = p.id
                WHERE p.company_id = :cid
                  AND (:status = -1 OR p.status = :status)
            )
            
            SELECT DISTINCT ON (rt.id)
                rt.id AS id,
                rt.company_id AS companyId,
            
                rt.parent_id AS parentId,
            
                p.code AS parentCode,
                p.name AS parentName,
            
                CASE
                    WHEN p.code IS NOT NULL
                    THEN CONCAT(p.code, ' - ', p.name)
                    ELSE NULL
                END AS parentDisplayName,
            
                rt.root_id AS rootId,
            
                rt.code AS code,
                rt.name AS name,
                rt.description AS description,
            
                CAST(rt.path AS text) AS path,
            
                rt.level AS level,
            
                rt.from_date AS fromDate,
                rt.to_date AS toDate,
            
                rt.priority AS priority,
            
                rt.inherit_mode AS inheritMode,
            
                rt.status AS status,
            
                rt.modified_date AS modifiedDate,
            
                BOOL_OR(rt.matched) OVER (PARTITION BY rt.id) AS matched
            
            FROM RuleTree rt
            LEFT JOIN {h-schema}price_rule p
                   ON p.id = rt.parent_id
            
            ORDER BY rt.id, rt.level ASC
            """, nativeQuery = true)
    Stream<RuleListProjection> listTree(
            @Param("cid") Long cid,
            @Param("keyword") String keyword,
            @Param("id") Long id,
            @Param("parentId") Long parentId,
            @Param("status") Integer status,
            @Param("fromDate") Instant fromDate,
            @Param("toDate") Instant toDate
    );

    Optional<PriceRule> findByCompanyIdAndId(Long companyId, Long id);

    @Query(value = """
            SELECT EXISTS (
                SELECT 1
                FROM {h-schema}price_rule r
                WHERE r.company_id = :cid
                  AND r.status = 1
                  AND r.code = :code
                  AND (
                        (:parentId IS NULL AND r.parent_id IS NULL)
                        OR r.parent_id = :parentId
                  )
                  AND (
                        :excludeId IS NULL
                        OR r.id <> :excludeId
                  )
                  AND (
                       (r.to_date IS NULL AND CAST(:toDate AS timestamptz) IS NULL)
                       OR (r.to_date IS NULL AND CAST(:toDate AS timestamptz) >= r.from_date)
                       OR (CAST(:toDate AS timestamptz) IS NULL AND r.to_date >= CAST(:fromDate AS timestamptz))
                       OR (
                           r.to_date IS NOT NULL
                           AND CAST(:toDate AS timestamptz) IS NOT NULL
                           AND r.from_date <= CAST(:toDate AS timestamptz)
                           AND r.to_date >= CAST(:fromDate AS timestamptz)
                       )
                  )
            )
            """, nativeQuery = true)
    boolean existsOverlap(
            @Param("cid") Long cid,
            @Param("parentId") Long parentId,
            @Param("code") String code,
            @Param("fromDate") Instant fromDate,
            @Param("toDate") Instant toDate,
            @Param("excludeId") Long excludeId
    );

}