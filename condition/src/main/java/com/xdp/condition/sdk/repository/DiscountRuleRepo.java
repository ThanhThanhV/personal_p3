package com.xdp.condition.sdk.repository;

import com.xdp.condition.sdk.dto.projection.DiscountRuleProjection;
import com.xdp.condition.sdk.model.DiscountRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;
import java.util.stream.Stream;

@Repository
public interface DiscountRuleRepo extends JpaRepository<DiscountRule, Long> {

    @Query(value = """
            WITH RECURSIVE RuleTree AS (
                SELECT
                    r.*,
                    TRUE AS matched
                FROM {h-schema}discount_rule r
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
                FROM {h-schema}discount_rule p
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
            LEFT JOIN {h-schema}discount_rule p
                   ON p.id = rt.parent_id
            
            ORDER BY rt.id, rt.level ASC
            """, nativeQuery = true)
    Stream<DiscountRuleProjection> listTree(
            @Param("cid") Long cid,
            @Param("keyword") String keyword,
            @Param("id") Long id,
            @Param("parentId") Long parentId,
            @Param("status") Integer status,
            @Param("fromDate") Instant fromDate,
            @Param("toDate") Instant toDate
    );

    Optional<DiscountRule> findByCompanyIdAndId(Long companyId, Long id);

    @Query(value = """
            select exists (
                select 1
                from {h-schema}discount_rule r
                where r.company_id = :cid
                  and r.status = 1
                  and r.code = :code
                  and (
                        (:parentId is null and r.parent_id is null)
                        or r.parent_id = :parentId
                  )
                  and (:excludeId is null or r.id <> :excludeId)
                  and r.from_date <= coalesce(:toDate, timestamp with time zone '9999-12-31 23:59:59+00')
                  and coalesce(r.to_date, timestamp with time zone '9999-12-31 23:59:59+00') >= :fromDate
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