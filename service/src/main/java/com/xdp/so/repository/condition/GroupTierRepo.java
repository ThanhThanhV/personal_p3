package com.xdp.so.repository.condition;

import com.xdp.so.model.condition.GroupTier;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface GroupTierRepo extends JpaRepository<GroupTier, Long> {

    Optional<GroupTier> findByCompanyIdAndId(Long companyId, Long id);

    @Query(value = "select exists (select 1 " +
            "from GroupTier c " +
            "where c.companyId = :cid " +
            "and c.code = :code " +
            "and c.id != coalesce(:id,-1L) " +
            "and c.type = :type)")
    Boolean existsByCompanyIdAndCodeAndIdIsNot(@Param("cid") Long companyId,
                                               @Param("code") String code,
                                               @Param("id") Long id,
                                               @Param("type")String type);

    @Query(value = """ 
            select c.*
            from {h-schema}group_tier c 
            where c.company_id = :cid 
            and c.type = :type
            and (:search = '#' or LOWER(unaccent(concat(c.code,' ',c.name,' ',coalesce(c.description,'')))) like lower(unaccent(concat('%', cast(:search as text), '%'))))
            and (c.level = :level or :level = -1)
            and (c.status = :status or :status = -1) """, nativeQuery = true)
    Page<GroupTier> search(@Param("cid") Long companyId,
                           @Param("status") Integer status,
                           @Param("search") String search,
                           @Param("level") Integer level,
                           @Param("type") String type,
                           Pageable pageable);

    @Query(value = """ 
            select c.*
            from {h-schema}group_tier c 
            where c.company_id = :cid 
            and c.type = :type
            and (:search = '#' or LOWER(unaccent(concat(c.code,' ',c.name,' ',coalesce(c.description,'')))) like lower(unaccent(concat('%', cast(:search as text), '%'))))
            and (c.level = :level or :level = -1)
            and (c.status = :status or :status = -1) """, nativeQuery = true)
    List<GroupTier> getList(@Param("cid") Long companyId,
                            @Param("status") Integer status,
                            @Param("search") String search,
                            @Param("level") Integer level,
                            @Param("type") String type);
}
