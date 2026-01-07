package com.xdp.so.repository.condition;

import com.xdp.scm_so.sdk.dto.ConditionDTO;
import com.xdp.so.model.condition.Condition;
import jakarta.transaction.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Repository
public interface ConditionRepo extends JpaRepository<Condition, Long> {

    Optional<Condition> findByCompanyIdAndId(Long companyId, Long id);

    Optional<Condition> findByCompanyIdAndBusinessKeyAndApplicationAndConditionType(Long companyId, String businessKey, String application, String conditionType);

    @Query(value = "select exists (select 1 " +
            "from Condition c " +
            "where c.companyId = :cid " +
            "and c.code = :code " +
            "and c.id != :id " +
            "and c.conditionType = :conditionType " +
            "and c.application = :application)")
    Boolean existsCode(@Param("cid") Long cid,
                       @Param("code") String code,
                       @Param("id") Long id,
                       @Param("conditionType") String conditionType,
                       @Param("application") String application);

    @Query(value = "select exists (select 1 " +
            "from Condition c " +
            "where c.companyId = :cid " +
            "and c.code = :code " +
            "and c.businessKey != :businessKey " +
            "and c.conditionType = :conditionType " +
            "and c.application = :application)")
    Boolean existsCodeByBusinessKey(@Param("cid") Long cid,
                                    @Param("code") String code,
                                    @Param("businessKey") String businessKey,
                                    @Param("conditionType") String conditionType,
                                    @Param("application") String application);

    @Modifying
    @Transactional
    @Query(value = """
            WITH RECURSIVE subtree AS (
                SELECT c.id,
                       c.parent_id,
                       CASE
                           WHEN c.parent_id IS NULL THEN c.id::text::ltree
                           ELSE c.path
                       END AS path
                FROM {h-schema}condition c
                WHERE c.company_id = :cid
                  AND c.id = :conditionId
                UNION ALL
                SELECT c.id,
                       c.parent_id,
                       s.path || c.id::text::ltree
                FROM {h-schema}condition c
                JOIN subtree s ON c.parent_id = s.id
                WHERE c.company_id = :cid
            )
            UPDATE {h-schema}condition g
            SET path = s.path
            FROM subtree s
            WHERE g.id = s.id
              AND g.path IS DISTINCT FROM s.path;
            """, nativeQuery = true)
    void updatePathByConditionId(@Param("cid") Long cid,
                                 @Param("conditionId") Long conditionId);

    @Query(name = "Condition.search", nativeQuery = true)
    Page<ConditionDTO> search(@Param("cid") Long cid,
                              @Param("application") String application,
                              @Param("conditionType") String conditionType,
                              @Param("search") String search,
                              @Param("status") Integer status,
                              Pageable pageable);

    @Query(name = "Condition.search", nativeQuery = true)
    List<ConditionDTO> getList(@Param("cid") Long cid,
                               @Param("application") String application,
                               @Param("conditionType") String conditionType,
                               @Param("search") String search,
                               @Param("status") Integer status);

    @Query(value = "select new com.xdp.scm_so.sdk.dto.ConditionDTO(c.id,c.code,c.name,c.parentId,c.conditionType,c.application,ct.fieldKey) " +
            "from Condition c " +
            "inner join ConditionType ct on c.companyId = ct.companyId and c.application = ct.application and c.conditionType = ct.code " +
            "where c.companyId = :cid " +
            "and ct.fieldKey in :fieldKeys " +
            "and ct.status = 1 " +
            "and c.effectiveDate <= current_timestamp " +
            "and (c.expiryDate is null or c.expiryDate >= current_timestamp)")
    List<ConditionDTO> getByFieldKeyAvailable(@Param("cid") Long cid,
                                              @Param("fieldKeys") Set<String> fieldKeys);
}
