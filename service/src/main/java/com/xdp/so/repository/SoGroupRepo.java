package com.xdp.so.repository;

import com.xdp.lib.repo.BaseRepo;
import com.xdp.so.dto.projection.SaleGroupResponse;
import com.xdp.so.dto.response.BaseSoGroup;
import com.xdp.so.model.SoGroup;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

@Repository
public interface SoGroupRepo extends BaseRepo<SoGroup, Long> {
    Optional<SoGroup> findByCompanyIdAndTypeAndCode(Long cid, String type, String code);

    @Query("select c.code from SoGroup c where c.companyId= :companyId and c.type= :type and c.code in :codes")
    List<String> getCode(@Param("companyId") Long companyId, @Param("type") String type, @Param("codes") Set<String> codes);

    @Query("select c from SoGroup c where c.companyId= :companyId and c.type= :type and c.code in :codes")
    Stream<SoGroup> getGroupByCodes(@Param("companyId") Long companyId, @Param("type") String type, @Param("codes") Set<String> codes);

    Optional<SoGroup> findByCompanyIdAndId(Long cid, Long id);

    Optional<SoGroup> findByCompanyIdAndCode(Long cid, String code);

    @Query("SELECT c FROM SoGroup c WHERE c.companyId = :companyId AND c.parentId = :parentId AND c.status = :status")
    List<SoGroup> findByCompanyIdAndParentIdAndStatus(@Param("companyId") Long companyId, @Param("parentId") Long parentId, @Param("status") Integer status);

    @Query("select new com.xdp.so.dto.response.BaseSoGroup(c.id, c.parentId, c.code, c.name, c.type, c.description, c.status) " +
            " from SoGroup c where c.companyId = :cid and c.id in :ids ")
    Stream<BaseSoGroup> findByIds(@Param("cid") Long cid, @Param("ids") Set<Long> ids);


    @Query("""
            SELECT pg
            FROM SoGroup pg
            WHERE pg.companyId = :companyId
              AND (
                   LOWER(CONCAT(
                       COALESCE(pg.code, ''),
                       COALESCE(pg.name, '')
                   )) LIKE CONCAT('%', LOWER(:keyword), '%')
                   OR :keyword = '#'
              )
              AND (:type = '#' OR pg.type = :type)
              AND (-1 = :status OR pg.status = :status)
            ORDER BY pg.createDate DESC
            """)
    Page<SoGroup> search(
            @Param("companyId") Long companyId,
            @Param("keyword") String keyword,
            @Param("type") String type,
            @Param("status") Integer status,
            Pageable pageable
    );

    @Query(
            value = """
                    SELECT sg.*
                    FROM {h-schema}so_group sg
                    JOIN {h-schema}involve i ON i.entity_id = sg.id 
                        AND i.entity = 'SoGroup'
                    WHERE sg.company_id = :cid
                        AND i.company_id = :cid
                        AND i.involve_id = :uid
                    ORDER BY sg.create_date DESC
                    """,
            nativeQuery = true)
    Stream<SoGroup> getListByUser(
            @Param("cid") Long cid,
            @Param("uid") String uid
    );

    @Query(
            value = """
                    SELECT
                       sg.id,
                       sg.parent_id,
                       sg.code,
                       sg.name,
                       sg.description,
                       sg.type,
                       sg.status,
                       sg.orgs,
                       array_agg(i.involve_id) AS involveIds
                    FROM {h-schema}so_group sg
                    JOIN {h-schema}involve i ON i.entity_id = sg.id AND i.entity = 'SoGroup'
                    WHERE sg.company_id = :cid AND i.company_id = :cid
                    GROUP BY
                        sg.id,
                        sg.parent_id,
                        sg.code,
                        sg.name,
                        sg.description,
                        sg.type,
                        sg.status,
                        sg.orgs
                    ORDER BY MAX(sg.create_date) DESC
                    """,
            nativeQuery = true)
    Stream<SaleGroupResponse> getListBy(
            @Param("cid") Long cid
    );

}
