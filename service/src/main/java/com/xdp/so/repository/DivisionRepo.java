package com.xdp.so.repository;

import com.xdp.so.dto.response.BasePurGroup;
import com.xdp.so.model.Division;
import com.xdp.lib.repo.BaseRepo;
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
public interface DivisionRepo extends BaseRepo<Division, Long> {
    Optional<Division> findByCompanyIdAndTypeAndCode(Long cid, String type, String code);

    @Query("select c.code from Division c where c.companyId= :companyId and c.type= :type and c.code in :codes")
    List<String> getCode(@Param("companyId") Long companyId, @Param("type") String type, @Param("codes") Set<String> codes);

    @Query("select c from Division c where c.companyId= :companyId and c.type= :type and c.code in :codes")
    Stream<Division> getDivisionByCodes(@Param("companyId") Long companyId, @Param("type") String type, @Param("codes") Set<String> codes);

    Optional<Division> findByCompanyIdAndId(Long cid, Long id);

    @Query("select new com.xdp.so.dto.response.BasePurGroup(c.id, c.parentId, c.code, c.name, c.type, c.description, c.status) " +
            " from Division c where c.companyId = :cid and c.id in :ids ")
    Stream<BasePurGroup> findByIds(@Param("cid") Long cid, @Param("ids") Set<Long> ids);

    @Query("SELECT c FROM Division c " +
            "WHERE c.companyId = :companyId " +
            "AND (LOWER(CONCAT( " +
            "       COALESCE(c.code, ''), " +
            "       COALESCE(c.name, ''))) " +
            "   LIKE CONCAT('%', LOWER(:keyword), '%') OR :keyword = '#') " +
            "AND (-1 = :status OR c.status = :status) " +
            "AND (:type = '#' OR c.type = :type) " +
            "ORDER BY c.createDate DESC")
    Page<Division> findByCompanyId(
            @Param("companyId") Long companyId,
            @Param("keyword") String keyword,
            @Param("status") Integer status,
            @Param("type") String type,
            Pageable pageable
    );
}