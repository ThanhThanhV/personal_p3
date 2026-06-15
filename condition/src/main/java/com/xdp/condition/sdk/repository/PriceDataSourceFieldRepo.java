package com.xdp.condition.sdk.repository;

import com.xdp.condition.sdk.model.PriceDataSourceField;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PriceDataSourceFieldRepo extends JpaRepository<PriceDataSourceField, Long> {

    Optional<PriceDataSourceField> findByCompanyIdAndId(Long companyId, Long id);

    boolean existsByPriceDataSourceIdAndFieldKeyAndIdNot(Long priceDataSourceId, String fieldKey, Long id);

    List<PriceDataSourceField> findByPriceDataSourceId(Long priceDataSourceId);

    List<PriceDataSourceField> findByPriceDataSourceIdAndStatus(Long priceDataSourceId, Integer status);

    Optional<PriceDataSourceField> findByPriceDataSourceIdAndFieldKey(Long priceDataSourceId, String fieldKey);
    List<PriceDataSourceField> findByCompanyIdAndPriceDataSourceIdAndIsBase(Long companyId, Long priceDataSourceId, Boolean isBase);
}