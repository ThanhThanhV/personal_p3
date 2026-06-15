package com.xdp.condition.sdk.repository;

import com.xdp.condition.sdk.model.PricingFormula;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FormulaRepo extends JpaRepository<PricingFormula, Long> {

    Optional<PricingFormula> findByCompanyIdAndId(Long companyId, Long id);

    Optional<PricingFormula> findByCompanyIdAndFormulaCode(Long companyId, String formulaCode);

    /**
     * @param keyword   chuỗi {@code %text%}, hoặc {@code #} để bỏ qua lọc keyword
     * @param groupCode mã nhóm, hoặc {@code #} để bỏ qua lọc nhóm
     * @param status    1=active, 0=deleted, -1=tất cả
     */
    @Query(value = """
            SELECT * FROM {h-schema}pricing_formula f
            WHERE f.company_id = :cid
              AND (
                :keyword = '#'
                OR LOWER(UNACCENT(CONCAT(COALESCE(f.formula_code, ''), '.', COALESCE(f.formula_name, ''))))
                   LIKE LOWER(UNACCENT(:keyword))
              )
              AND (:groupCode = '#' OR f.group_code = :groupCode)
              AND (f.status = :status OR :status = -1)
            ORDER BY f.create_date DESC
            """, nativeQuery = true)
    Page<PricingFormula> search(
            @Param("cid")       Long cid,
            @Param("keyword")   String keyword,
            @Param("groupCode") String groupCode,
            @Param("status")    Integer status,
            Pageable pageable
    );

    @Query("SELECT CASE WHEN COUNT(f) > 0 THEN TRUE ELSE FALSE END " +
           "FROM PricingFormula f " +
           "WHERE f.companyId = :cid AND f.formulaCode = :code AND f.id != :id")
    Boolean existsCode(@Param("cid")  Long cid,
                       @Param("code") String code,
                       @Param("id")   Long id);

    @Query(value = """
            SELECT COUNT(*) FROM {h-schema}price_policy_rule r
            WHERE r.company_id = :cid AND r.formula_code = :formulaCode
            """, nativeQuery = true)
    int countUsedByPolicy(@Param("cid")         Long cid,
                          @Param("formulaCode") String formulaCode);

    @Query(value = """
            SELECT f.* FROM {h-schema}pricing_formula f
            WHERE f.company_id = :cid
              AND f.status != 0
              AND (
                :keyword = '#'
                OR LOWER(UNACCENT(COALESCE(f.formula_code, '') || '.' || COALESCE(f.formula_name, '')))
                   LIKE LOWER(UNACCENT(:keyword))
                OR f.group_code IN (
                  SELECT g.group_code FROM {h-schema}pricing_formula_group g
                  WHERE g.company_id = :cid
                    AND LOWER(UNACCENT(COALESCE(g.group_code, '') || '.' || COALESCE(g.group_name, '')))
                        LIKE LOWER(UNACCENT(:keyword))
                )
              )
            ORDER BY f.group_code, f.create_date DESC
            """, nativeQuery = true)
    List<PricingFormula> searchForTree(@Param("cid")     Long cid,
                                       @Param("keyword") String keyword);
}
