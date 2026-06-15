package com.xdp.condition.sdk.repository;

import com.xdp.condition.sdk.model.PricingFormulaVariable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FormulaVariableRepo extends JpaRepository<PricingFormulaVariable, Long> {

    List<PricingFormulaVariable> findAllByCompanyIdAndFormulaCodeOrderByCreateDateAsc(Long companyId, String formulaCode);

    Optional<PricingFormulaVariable> findByCompanyIdAndId(Long companyId, Long id);

    @Query("SELECT CASE WHEN COUNT(v) > 0 THEN TRUE ELSE FALSE END " +
           "FROM PricingFormulaVariable v " +
           "WHERE v.companyId = :cid AND v.formulaCode = :formulaCode " +
           "AND v.variableCode = :code AND v.id != :excludeId")
    Boolean existsCode(@Param("cid")         Long cid,
                       @Param("formulaCode") String formulaCode,
                       @Param("code")        String code,
                       @Param("excludeId")   Long excludeId);
}
