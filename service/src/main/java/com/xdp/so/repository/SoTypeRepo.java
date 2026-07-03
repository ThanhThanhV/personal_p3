package com.xdp.so.repository;

import com.xdp.so.dto.response.BaseType;
import com.xdp.so.model.SoType;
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
public interface SoTypeRepo extends BaseRepo<SoType, Long> {
    Optional<SoType> findByCompanyIdAndCode(Long cid, String code);

    @Query("select c.code from SoType c where c.companyId= :companyId and c.code in :codes")
    List<String> getCode(@Param("companyId") Long companyId, @Param("codes") Set<String> codes);

    @Query("select c from SoType c where c.companyId= :companyId and c.code in :codes")
    Stream<SoType> getTypeByCodes(@Param("companyId") Long companyId, @Param("codes") Set<String> codes);

    Optional<SoType> findByCompanyIdAndId(Long cid, Long id);

    @Query("select new com.xdp.so.dto.response.BaseType(c.id, c.code, c.name, c.description, c.status, null) " +
            " from SoType c where c.companyId = :cid and c.id in :ids ")
    Stream<BaseType> findByIds(@Param("cid") Long cid, @Param("ids") Set<Long> ids);

    @Query("SELECT c FROM SoType c" +
            "    WHERE c.companyId = :companyId " +
            "       AND (LOWER(CONCAT( " +
            "               COALESCE(c.code, ''), " +
            "               COALESCE(c.name, ''))) " +
            "           LIKE CONCAT('%', LOWER(:keyword), '%') OR :keyword = '#')  AND (-1 = :status OR c.status = :status) " +
            "    ORDER BY c.createDate DESC ")
    Page<SoType> searchPage(
            @Param("companyId") Long companyId,
            @Param("keyword") String keyword,
            @Param("status") Integer status,
            Pageable pageable
    );

    @Query("SELECT c FROM SoType c" +
            "    WHERE c.companyId = :companyId " +
            "       AND (LOWER(CONCAT( " +
            "               COALESCE(c.code, ''), " +
            "               COALESCE(c.name, ''))) " +
            "           LIKE CONCAT('%', LOWER(:keyword), '%') OR :keyword = '#')  AND (-1 = :status OR c.status = :status) " +
            "    ORDER BY c.createDate DESC ")
    List<SoType> getList(
            @Param("companyId") Long companyId,
            @Param("keyword") String keyword,
            @Param("status") Integer status
    );
}