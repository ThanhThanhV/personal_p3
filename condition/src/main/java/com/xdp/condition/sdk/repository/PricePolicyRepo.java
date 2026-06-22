package com.xdp.condition.sdk.repository;

import com.xdp.condition.sdk.model.PricePolicy;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PricePolicyRepo extends JpaRepository<PricePolicy, Long> {

    /**
     * Tìm một chính sách theo companyId + id.
     * Dùng để load entity trước khi update/delete/submit/approve/reject.
     */
    Optional<PricePolicy> findByCompanyIdAndId(Long companyId, Long id);

    /**
     * Tìm kiếm phân trang với các điều kiện lọc tuỳ chọn.
     *
     * @param cid     companyId của tenant hiện tại
     * @param keyword chuỗi tìm kiếm dạng {@code %text%}, hoặc {@code #} để bỏ qua lọc keyword
     * @param status  1=active, 0=deleted, -1=tất cả
     * @param state   DRAFT/PENDING_APPROVE/APPROVED/REJECTED, hoặc null=tất cả
     */
    @Query(value = """
            SELECT * FROM {h-schema}price_policy p
            WHERE p.company_id = :cid
              AND (
                :keyword = '#'
                OR LOWER(UNACCENT(CONCAT(COALESCE(p.code, ''), '.', COALESCE(p.name, ''))))
                   LIKE LOWER(UNACCENT(:keyword))
              )
              AND (p.status = :status OR :status = -1)
              AND (p.state = :state OR CAST(:state AS TEXT) IS NULL)
            ORDER BY p.create_date DESC
            """, nativeQuery = true)
    Page<PricePolicy> search(
            @Param("cid")     Long cid,
            @Param("keyword") String keyword,
            @Param("status")  Integer status,
            @Param("state")   String state,
            Pageable pageable
    );

    /**
     * Kiểm tra code đã tồn tại trong cùng công ty chưa (loại trừ bản ghi hiện tại).
     * Dùng để validate trùng code khi tạo mới (currentId = -1) hoặc cập nhật.
     */
    @Query("SELECT CASE WHEN COUNT(p) > 0 THEN TRUE ELSE FALSE END " +
           "FROM PricePolicy p " +
           "WHERE p.companyId = :cid AND p.code = :code AND p.id != :id")
    Boolean existsCode(@Param("cid")  Long cid,
                       @Param("code") String code,
                       @Param("id")   Long id);

    /**
     * Đếm số policy đang dùng formulaCode này và còn hiệu lực (toDate IS NULL hoặc toDate >= NOW()).
     * Dùng để chặn việc hủy kích hoạt formula khi vẫn còn policy liên kết.
     */
    @Query(value = """
            SELECT COUNT(*) FROM {h-schema}price_policy p
            JOIN {h-schema}price_policy_rule r ON r.policy_id = p.id AND r.company_id = p.company_id
            WHERE p.company_id = :cid
              AND r.formula_code = :formulaCode
              AND p.status != 0
              AND (p.to_date IS NULL OR p.to_date >= NOW())
            """, nativeQuery = true)
    int countActivePoliciesByFormulaCode(@Param("cid")         Long cid,
                                         @Param("formulaCode") String formulaCode);

    /**
     * Đếm số policy đang dùng đúng phiên bản formula này và còn hiệu lực.
     * Dùng để chặn việc hủy kích hoạt (deactivate) một version khi vẫn còn policy liên kết.
     */
    @Query(value = """
            SELECT COUNT(*) FROM {h-schema}price_policy p
            JOIN {h-schema}price_policy_rule r ON r.policy_id = p.id AND r.company_id = p.company_id
            WHERE p.company_id = :cid
              AND r.formula_code = :formulaCode
              AND r.formula_version = :versionCode
              AND p.status != 0
              AND (p.to_date IS NULL OR p.to_date >= NOW())
            """, nativeQuery = true)
    int countActivePoliciesByFormulaVersion(@Param("cid")         Long cid,
                                            @Param("formulaCode") String formulaCode,
                                            @Param("versionCode") String versionCode);

    /**
     * Tất cả policy đang dùng một công thức giá (join với price_policy_rule).
     */
    @Query(value = """
            SELECT p.* FROM {h-schema}price_policy p
            JOIN {h-schema}price_policy_rule r ON r.policy_id = p.id AND r.company_id = p.company_id
            WHERE p.company_id = :cid
              AND r.formula_code = :formulaCode
              AND p.status != 0
            ORDER BY p.create_date DESC
            """, nativeQuery = true)
    List<PricePolicy> findByFormulaCode(@Param("cid")         Long cid,
                                        @Param("formulaCode") String formulaCode);

    @Query("SELECT COUNT(p) FROM PricePolicy p WHERE p.companyId = :cid AND p.state = 'PENDING_APPROVE' AND p.status = 1")
    Long countPendingApprove(@Param("cid") Long cid);
}
