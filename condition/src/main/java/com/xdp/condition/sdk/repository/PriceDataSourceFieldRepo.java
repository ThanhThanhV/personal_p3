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

    @Query("SELECT f FROM PriceDataSourceField f WHERE f.priceDataSourceId = :priceDataSourceId " +
           "AND (:field IS NULL OR LOWER(f.fieldKey) LIKE LOWER(CONCAT('%', :field, '%')) OR LOWER(f.fieldName) LIKE LOWER(CONCAT('%', :field, '%'))) " +
           "AND (:role IS NULL OR f.role = :role) " +
           "AND (:type IS NULL OR f.type = :type)")
    List<PriceDataSourceField> search(@Param("priceDataSourceId") Long priceDataSourceId,
                                      @Param("field") String field,
                                      @Param("role") String role,
                                      @Param("type") String type);
}