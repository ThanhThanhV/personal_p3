package com.xdp.so.repository.condition;

import com.xdp.so.model.condition.GroupTierEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Date;
import java.util.List;
import java.util.Optional;

@Repository
public interface GroupTierEntityRepo extends JpaRepository<GroupTierEntity, Long> {

    Optional<GroupTierEntity> findByCompanyIdAndId(Long companyId, Long id);

    @Query(value = """
            select exists (select 1
            from {h-schema}group_tier_entity g
            where g.company_id = :cid
            and g.group_tier_id = :groupTierId
            and g.entity_code in :entityCodes
            and g.from_date <= coalesce(:toDate, g.from_date)
            and (g.to_date >= coalesce(:fromDate, g.to_date) or g.to_date is null)
            and g.status = :status)
            """, nativeQuery = true)
    Boolean checkExistEntityFromTo(@Param("cid") Long cid,
                                   @Param("groupTierId") Long groupTierId,
                                   @Param("entityCodes") List<String> entityCodes,
                                   @Param("fromDate") Date fromDate,
                                   @Param("toDate") Date toDate,
                                   @Param("status") Integer status);

    @Query(value = """
            select exists (select 1
            from {h-schema}group_tier_entity g
            where g.company_id = :cid
            and g.group_tier_id = :groupTierId
            and g.id != :id
            and g.from_date <= coalesce(:toDate, g.from_date)
            and (g.to_date >= coalesce(:fromDate, g.to_date) or g.to_date is null)
            and g.status = :status)
            """, nativeQuery = true)
    Boolean checkExistEntityFromTo(@Param("cid") Long cid,
                                   @Param("groupTierId") Long groupTierId,
                                   @Param("id") Long id,
                                   @Param("fromDate") Date fromDate,
                                   @Param("toDate") Date toDate,
                                   @Param("status") Integer status);

    @Query(value = "select g " +
            "from GroupTierEntity g " +
            "where g.companyId = :cid " +
            "and (g.groupTierId = :groupTierId or :groupTierId = -1L) " +
            "and (g.entityCode = :entityCode or :entityCode = '#') " +
            "order by g.modifiedDate desc")
    Page<GroupTierEntity> search(@Param("cid") Long cid,
                                 @Param("groupTierId") Long groupTierId,
                                 @Param("entityCode") String entityCode,
                                 Pageable pageable);

    @Query(value = "select g " +
            "from GroupTierEntity g " +
            "where g.companyId = :cid " +
            "and (g.groupTierId = :groupTierId or :groupTierId = -1L) " +
            "and (g.entityCode = :entityCode or :entityCode = '#') " +
            "order by g.modifiedDate desc")
    List<GroupTierEntity> getList(@Param("cid") Long cid,
                                 @Param("groupTierId") Long groupTierId,
                                 @Param("entityCode") String entityCode);
}
