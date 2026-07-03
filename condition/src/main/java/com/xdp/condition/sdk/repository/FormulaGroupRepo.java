package com.xdp.condition.sdk.repository;

import com.xdp.condition.sdk.model.PricingFormulaGroup;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FormulaGroupRepo extends JpaRepository<PricingFormulaGroup, Long> {

    Optional<PricingFormulaGroup> findByCompanyIdAndId(Long companyId, Long id);

    /**
     * @param keyword chuỗi {@code %text%}, hoặc {@code #} để bỏ qua lọc keyword
     * @param status  1=active, 0=deleted, -1=tất cả
     */
    @Query(value = """
            SELECT * FROM {h-schema}pricing_formula_group g
            WHERE g.company_id = :cid
              AND (
                :keyword = '#'
                OR LOWER(UNACCENT(CONCAT(COALESCE(g.group_code, ''), '.', COALESCE(g.group_name, ''))))
                   LIKE LOWER(UNACCENT(:keyword))
              )
              AND (g.status = :status OR :status = -1)
            ORDER BY g.create_date DESC
            """, nativeQuery = true)
    Page<PricingFormulaGroup> search(
            @Param("cid")     Long cid,
            @Param("keyword") String keyword,
            @Param("status")  Integer status,
            Pageable pageable
    );

    @Query("SELECT CASE WHEN COUNT(g) > 0 THEN TRUE ELSE FALSE END " +
           "FROM PricingFormulaGroup g " +
           "WHERE g.companyId = :cid AND g.groupCode = :code AND g.id != :id")
    Boolean existsCode(@Param("cid")  Long cid,
                       @Param("code") String code,
                       @Param("id")   Long id);

    List<PricingFormulaGroup> findByCompanyIdAndGroupCodeIn(Long companyId, List<String> groupCodes);

    boolean existsByCompanyIdAndGroupCode(Long companyId, String groupCode);

    /**
     * Non-paginated group search used by the tree endpoint.
     * @param keyword {@code %text%} for substring match, or {@code #} to return all non-deleted groups
     */
    @Query(value = """
            SELECT * FROM {h-schema}pricing_formula_group g
            WHERE g.company_id = :cid
              AND g.status != 0
              AND (
                :keyword = '#'
                OR LOWER(UNACCENT(COALESCE(g.group_code, '') || '.' || COALESCE(g.group_name, '')))
                   LIKE LOWER(UNACCENT(:keyword))
              )
            ORDER BY g.group_code
            """, nativeQuery = true)
    List<PricingFormulaGroup> searchAll(@Param("cid")     Long cid,
                                        @Param("keyword") String keyword);
}
