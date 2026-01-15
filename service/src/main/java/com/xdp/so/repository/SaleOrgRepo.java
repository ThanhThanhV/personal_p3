package com.xdp.so.repository;

import com.xdp.lib.repo.BaseRepo;
import com.xdp.scm_so.sdk.dto.SaleOrgDTO;
import com.xdp.so.dto.projection.SaleOrgResponse;
import com.xdp.so.dto.response.BaseSoOrg;
import com.xdp.so.model.SaleOrg;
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
public interface SaleOrgRepo extends BaseRepo<SaleOrg, Long> {
    Optional<SaleOrg> findByCompanyIdAndTypeAndCode(Long cid, String type, String code);

    @Query("select c.code from SaleOrg c where c.companyId= :companyId and c.type= :type and c.code in :codes")
    List<String> getCode(@Param("companyId") Long companyId, @Param("type") String type, @Param("codes") Set<String> codes);

    @Query("select c from SaleOrg c where c.companyId= :companyId and c.type= :type and c.code in :codes")
    Stream<SaleOrg> getSaleOrgByCodes(@Param("companyId") Long companyId, @Param("type") String type, @Param("codes") Set<String> codes);

    Optional<SaleOrg> findByCompanyIdAndId(Long cid, Long id);

    Optional<SaleOrg> findByCompanyIdAndCode(Long cid, String code);

    @Query("select new com.xdp.so.dto.response.BaseSoOrg(c.id, c.parentId, c.code, c.name, c.type, c.description, c.status) " +
            " from SaleOrg c where c.companyId = :cid and c.id in :ids ")
    Stream<BaseSoOrg> findByIds(@Param("cid") Long cid, @Param("ids") Set<Long> ids);

    @Query("SELECT c FROM SaleOrg c " +
            "WHERE c.companyId = :companyId " +
            "AND (LOWER(CONCAT( " +
            "       COALESCE(c.code, ''), " +
            "       COALESCE(c.name, ''))) " +
            "   LIKE CONCAT('%', LOWER(:keyword), '%') OR :keyword = '#') " +
            "AND (-1 = :status OR c.status = :status) " +
            "AND (:type = '#' OR c.type = :type) " +
            "ORDER BY c.createDate DESC")
    Page<SaleOrg> search(
            @Param("companyId") Long companyId,
            @Param("keyword") String keyword,
            @Param("status") Integer status,
            @Param("type") String type,
            Pageable pageable
    );

    @Query("SELECT c " +
            "FROM SaleOrg c " +
            "WHERE c.companyId = :companyId " +
            "AND (LOWER(CONCAT( " +
            "       COALESCE(c.code, ''), " +
            "       COALESCE(c.name, ''))) " +
            "   LIKE CONCAT('%', LOWER(:keyword), '%') OR :keyword = '#') " +
            "AND (:status = -1 OR c.status = :status) " +
            "AND (:type = '#' OR c.type = :type) " +
            "ORDER BY c.createDate DESC")
    List<SaleOrg> getList(
            @Param("companyId") Long companyId,
            @Param("keyword") String keyword,
            @Param("status") Integer status,
            @Param("type") String type
    );

    @Query("SELECT new com.xdp.scm_so.sdk.dto.SaleOrgDTO(c.id,c.parentId,c.code,c.name,c.type,c.status) " +
            "FROM SaleOrg c " +
            "WHERE c.companyId = :companyId " +
            "AND (:status = -1 OR c.status = :status) " +
            "AND (:type = '#' OR c.type = :type) " +
            "ORDER BY c.createDate DESC")
    List<SaleOrgDTO> getListBase(
            @Param("companyId") Long companyId,
            @Param("status") Integer status,
            @Param("type") String type
    );

    @Query(
            value = """
                    WITH sg_scope AS (
                        SELECT DISTINCT
                               sg.id        AS sale_group_id,
                               o            AS org_id
                        FROM {h-schema}so_group sg
                        JOIN {h-schema}involve i
                          ON i.entity = 'SoGroup'
                         AND i.entity_id = sg.id
                         AND i.company_id = :cid
                        CROSS JOIN unnest(sg.orgs) o
                        WHERE '#' = :uid OR i.involve_id = :uid
                    )
                    SELECT DISTINCT
                        so.id                   AS id,
                        so.parent_id            AS parentId,
                        so.code                 AS code,
                        so.name                 AS name,
                        so.description          AS description,
                        so.type                 AS type,
                        so.status               AS status,
                        so.orgs                 AS orgs,
                        sg_scope.sale_group_id  AS saleGroupId
                    FROM {h-schema}sale_org so
                    JOIN sg_scope
                      ON sg_scope.org_id = so.id
                    WHERE so.company_id = :cid
                       OR '#' = :uid;
                    """,
            nativeQuery = true)
    Stream<SaleOrgResponse> getListByUser(
            @Param("cid") Long cid,
            @Param("uid") String uid
    );

    @Query(
            value = """
                    WITH sg_scope AS (
                        SELECT DISTINCT
                               sg.id        AS sale_group_id,
                               o            AS org_id
                        FROM {h-schema}so_group sg
                        JOIN {h-schema}involve i
                          ON i.entity = 'SoGroup'
                         AND i.entity_id = sg.id
                         AND i.company_id = :cid
                        CROSS JOIN unnest(sg.orgs) o
                    )
                    SELECT DISTINCT
                        so.id                   AS id,
                        so.parent_id            AS parentId,
                        so.code                 AS code,
                        so.name                 AS name,
                        so.description          AS description,
                        so.type                 AS type,
                        so.status               AS status,
                        so.orgs                 AS orgs,
                        sg_scope.sale_group_id  AS saleGroupId
                    FROM {h-schema}sale_org so
                    JOIN sg_scope
                      ON sg_scope.org_id = so.id
                    WHERE so.company_id = :cid
                    """,
            nativeQuery = true)
    Stream<SaleOrgResponse> getListBy(@Param("cid") Long cid);

}