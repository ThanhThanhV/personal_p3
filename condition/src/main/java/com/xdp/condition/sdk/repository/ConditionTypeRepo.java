package com.xdp.condition.sdk.repository;

import com.xdp.condition.sdk.dto.ConditionTypeDTO;
import com.xdp.condition.sdk.model.ConditionType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.Set;

@Repository
public interface ConditionTypeRepo extends JpaRepository<ConditionType, Long> {

    Optional<ConditionType> findByCompanyIdAndId(Long companyId, Long conditionTypeId);

    Optional<ConditionType> findByCompanyIdAndCodeAndApplication(Long companyId, String code, String application);

    @Query(value = "select new com.xdp.condition.sdk.dto.ConditionTypeDTO(c.code,c.application,c.sourceType,c.configs,c.fieldKey,c.tags) " +
            "from ConditionType c " +
            "where c.companyId = :cid " +
            "and c.fieldKey in :fieldKeys " +
            "and c.status = 1")
    List<ConditionTypeDTO> getByFieldKeyActive(@Param("cid") Long cid,
                                               @Param("fieldKeys") Set<String> fieldKeys);

    @Query(value = """
            SELECT *
            FROM {h-schema}condition_type c
            WHERE c.company_id = :cid
              AND (
                    :keyword = '#'
                    OR LOWER(
                        UNACCENT(
                            CONCAT(
                                COALESCE(c.code, ''),
                                '.',
                                COALESCE(c.name, ''),
                                '.',
                                COALESCE(c.description, ''),
                                '.',
                                COALESCE(c.field_key, ''),
                                '.',
                                COALESCE(c.application, '')
                            )
                        )
                    ) LIKE LOWER(UNACCENT(:keyword))
              )
              AND (
                    c.status = :status
                    OR :status = -1
              )
              AND (
                    :tagsString = '{}'
                    OR c.tags && CAST(:tagsString AS TEXT[])
              )
            ORDER BY c.create_date DESC
            """, nativeQuery = true)
    Page<ConditionType> search(
            @Param("cid") Long cid,
            @Param("keyword") String keyword,
            @Param("status") Integer status,
            @Param("tagsString") String tagsString,
            Pageable pageable
    );

    @Query(value = """
                        select *
                        from {h-schema}condition_type c
                        where c.company_id = :cid
                        and ((:search) = '#' or lower(unaccent(concat(c.code,'.',c.name,'.',coalesce(c.description,''),'.',c.field_key,'.',c.application))) like unaccent(:search))
                        and (c.status = :status or :status = -1)
                        and ('{}' = :tagsString or c.tags && CAST((:tagsString) AS TEXT[]))
            """, nativeQuery = true)
    List<ConditionType> getList(@Param("cid") Long cid,
                                @Param("search") String search,
                                @Param("status") Integer status,
                                @Param("tagsString") String tagsString);

    @Query(value = "select exists (select 1 " +
            "from ConditionType c " +
            "where c.companyId = :cid " +
            "and c.code = :code " +
            "and c.application = :application " +
            "and c.id != :id)")
    Boolean existsCodeAndApp(@Param("cid") Long cid,
                             @Param("code") String code,
                             @Param("application") String application,
                             @Param("id") Long id);

    @Query(value = "select exists (select 1 " +
            "from ConditionType c " +
            "where c.companyId = :cid " +
            "and c.fieldKey = :fieldKey " +
            "and c.id != :id)")
    Boolean existsFieldKey(@Param("cid") Long cid,
                           @Param("fieldKey") String fieldKey,
                           @Param("id") Long id);
}
