package com.xdp.condition.sdk.repository;

import com.xdp.condition.sdk.model.PriceDataSource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PriceDataSourceRepo extends JpaRepository<PriceDataSource, Long> {

    Optional<PriceDataSource> findByCompanyIdAndId(Long companyId, Long id);

    Optional<PriceDataSource> findByCompanyIdAndSourceCode(Long companyId, String sourceCode);

    boolean existsByCompanyIdAndSourceCodeAndIdNot(Long companyId, String sourceCode, Long id);

    Page<PriceDataSource> findByCompanyIdOrderByModifiedDateDesc(Long companyId, Pageable pageable);

    List<PriceDataSource> findByCompanyIdAndStatusOrderByModifiedDateDesc(Long companyId, Integer status);

    @Query("SELECT s FROM PriceDataSource s WHERE s.companyId = :companyId " +
            "AND (LOWER(s.sourceCode) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
            "     OR LOWER(s.sourceName) LIKE LOWER(CONCAT('%', :keyword, '%')))" +
            "ORDER BY s.modifiedDate DESC")
    Page<PriceDataSource> search(@Param("companyId") Long companyId,
                                 @Param("keyword") String keyword,
                                 Pageable pageable);
}
