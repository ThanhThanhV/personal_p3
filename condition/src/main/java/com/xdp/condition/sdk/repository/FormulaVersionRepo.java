package com.xdp.condition.sdk.repository;

import com.xdp.condition.sdk.model.PricingFormulaVersion;
import com.xdp.lib.repo.BaseRepo;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FormulaVersionRepo extends BaseRepo<PricingFormulaVersion, Long> {

    List<PricingFormulaVersion> findAllByCompanyIdAndFormulaCodeOrderByCreateDateAsc(Long companyId, String formulaCode);

    Optional<PricingFormulaVersion> findByCompanyIdAndId(Long companyId, Long id);

    long countByCompanyIdAndFormulaCode(Long companyId, String formulaCode);

    Optional<PricingFormulaVersion> findByCompanyIdAndFormulaCodeAndPublishStatus(
            Long companyId, String formulaCode, String publishStatus);

    Optional<PricingFormulaVersion> findByCompanyIdAndFormulaCodeAndVersionCode(
            Long companyId, String formulaCode, String versionCode);
}
