package com.xdp.condition.sdk.repository;

import com.xdp.condition.sdk.model.PriceDataSource;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PriceDataSourceRepo extends JpaRepository<PriceDataSource, Long> {

    Optional<PriceDataSource> findByCompanyIdAndId(Long companyId, Long id);

    Optional<PriceDataSource> findByCompanyIdAndSourceCode(Long companyId, String sourceCode);

    boolean existsByCompanyIdAndSourceCodeAndIdNot(Long companyId, String sourceCode, Long id);

    List<PriceDataSource> findByCompanyIdOrderByCreateDateDesc(Long companyId);

    List<PriceDataSource> findByCompanyIdAndStatus(Long companyId, Integer status);
}
