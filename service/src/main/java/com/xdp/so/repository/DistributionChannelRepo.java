package com.xdp.so.repository;

import com.xdp.so.dto.response.BaseDistributionChannel;
import com.xdp.so.model.DistributionChannel;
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
public interface DistributionChannelRepo extends BaseRepo<DistributionChannel, Long> {
    
    Optional<DistributionChannel> findByCompanyIdAndTypeAndCode(Long companyId, String type, String code);
    
    Optional<DistributionChannel> findByCompanyIdAndId(Long companyId, Long id);
    
    @Query("select d.code from DistributionChannel d where d.companyId = :companyId and d.type = :type and d.code in :codes")
    List<String> getCode(@Param("companyId") Long companyId, @Param("type") String type, @Param("codes") Set<String> codes);
    
    @Query("select d from DistributionChannel d where d.companyId = :companyId and d.type = :type and d.code in :codes")
    Stream<DistributionChannel> getDistributionChannelByCodes(@Param("companyId") Long companyId, @Param("type") String type, @Param("codes") Set<String> codes);
    
    @Query("select new com.xdp.so.dto.response.BaseDistributionChannel(d.id, d.parentId, d.code, d.name, d.type, d.description, d.status) " +
            "from DistributionChannel d where d.companyId = :companyId and d.id in :ids")
    Stream<BaseDistributionChannel> findByIds(@Param("companyId") Long companyId, @Param("ids") Set<Long> ids);
    
    @Query("SELECT d FROM DistributionChannel d " +
            "WHERE d.companyId = :companyId " +
            "AND (LOWER(CONCAT( " +
            "       COALESCE(d.code, ''), " +
            "       COALESCE(d.name, ''))) " +
            "   LIKE CONCAT('%', LOWER(:keyword), '%') OR :keyword = '#') " +
            "AND (-1 = :status OR d.status = :status) " +
            "AND (:type = '#' OR d.type = :type) " +
            "ORDER BY d.createDate DESC")
    Page<DistributionChannel> findByCompanyId(
            @Param("companyId") Long companyId,
            @Param("keyword") String keyword,
            @Param("status") Integer status,
            @Param("type") String type,
            Pageable pageable
    );
    
    @Query("SELECT d FROM DistributionChannel d " +
            "WHERE d.companyId = :companyId " +
            "AND d.parentId = :parentId " +
            "AND d.status = 1 " +
            "ORDER BY d.createDate DESC")
    List<DistributionChannel> findByCompanyIdAndParentId(@Param("companyId") Long companyId, @Param("parentId") Long parentId);
    
    @Query("SELECT d FROM DistributionChannel d " +
            "WHERE d.companyId = :companyId " +
            "AND d.type = :type " +
            "AND d.status = 1 " +
            "ORDER BY d.createDate DESC")
    List<DistributionChannel> findByCompanyIdAndType(@Param("companyId") Long companyId, @Param("type") String type);
}

