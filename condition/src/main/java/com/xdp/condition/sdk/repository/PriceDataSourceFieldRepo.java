package com.xdp.condition.sdk.repository;

import com.xdp.condition.sdk.model.PriceDataSourceField;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;


@Repository
public interface PriceDataSourceFieldRepo extends JpaRepository<PriceDataSourceField, Long>,
        JpaSpecificationExecutor<PriceDataSourceField> {

    Optional<PriceDataSourceField> findByCompanyIdAndId(Long companyId, Long id);

    boolean existsByPriceDataSourceIdAndFieldKeyAndIdNot(Long priceDataSourceId, String fieldKey, Long id);

    List<PriceDataSourceField> findByPriceDataSourceId(Long priceDataSourceId);

    List<PriceDataSourceField> findByCompanyIdAndPriceDataSourceId(Long companyId, Long priceDataSourceId);


    List<PriceDataSourceField> findByPriceDataSourceIdAndStatus(Long priceDataSourceId, Integer status);

    Optional<PriceDataSourceField> findByPriceDataSourceIdAndFieldKey(Long priceDataSourceId, String fieldKey);

    List<PriceDataSourceField> findByCompanyIdAndPriceDataSourceIdAndIsBase(Long companyId, Long priceDataSourceId, Boolean isBase);

    @Query("SELECT f FROM PriceDataSourceField f WHERE f.priceDataSourceId = :priceDataSourceId " +
            "AND (LOWER(f.fieldKey) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
            "     OR LOWER(f.fieldName) LIKE LOWER(CONCAT('%', :keyword, '%'))) " +
            "ORDER BY f.createDate DESC")
    List<PriceDataSourceField> search(@Param("priceDataSourceId") Long priceDataSourceId,
                                      @Param("keyword") String keyword);
}