package com.xdp.condition.sdk.repository;

import com.xdp.condition.sdk.model.PricingFormulaHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface FormulaHistoryRepo extends JpaRepository<PricingFormulaHistory, Long> {

    List<PricingFormulaHistory> findByCompanyIdAndFormulaIdOrderByCreateDateDesc(Long companyId, Long formulaId);
}
