package com.xdp.condition.sdk.repository;

import com.xdp.condition.sdk.model.PriceConditionType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PriceConditionTypeRepo extends JpaRepository<PriceConditionType, Long> {

    Optional<PriceConditionType> findByCompanyIdAndId(Long companyId, Long id);

    Optional<PriceConditionType> findByCompanyIdAndCode(Long companyId, String code);

    boolean existsByCompanyIdAndCodeAndIdNot(Long companyId, String code, Long id);

    List<PriceConditionType> findByCompanyIdAndStatus(Long companyId, Integer status);

    List<PriceConditionType> findByCompanyIdAndStatusAndAppType(Long companyId, Integer status, String appType);
}
