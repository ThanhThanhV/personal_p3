package com.xdp.so.stavian.service;

import com.xdp.so.stavian.dto.CreditUsageDTO;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

// TASK-006242 (FR-013) — Stavian: tính usedCredit = Σ SO approved − Σ SO payment SAP.
// Đặt trong module stavian/ vì SoPayment là bảng chỉ dùng cho SAP integration Stavian.
// Query dùng native SQL vì stavian/ không depend service/ (circular dep constraint).
// Phải ghi rõ schema: hibernate.default_schema không áp cho native query, search_path
// trên Stavian là "$user", public nên so_header không resolve được.
@Service
@RequiredArgsConstructor
public class StavianCreditUsageService {

    @PersistenceContext
    private EntityManager em;

    @Transactional(readOnly = true)
    public CreditUsageDTO computeForCustomer(Long companyId, String customerCode) {
        BigDecimal approved = queryScalar(
                "SELECT COALESCE(SUM(COALESCE(total_amount_after_tax, total_amount_before_tax, 0)), 0) " +
                        "FROM scm_so_service.so_header " +
                        "WHERE company_id = :cid AND status = 1 AND customer_code = :code",
                companyId, customerCode);

        BigDecimal paid = queryScalar(
                "SELECT COALESCE(SUM(base_amount_doc_currency), 0) " +
                        "FROM scm_so_service.sta_so_payment " +
                        "WHERE company_id = :cid AND status = 1 " +
                        "  AND (customer_account = :code OR account_number = :code)",
                companyId, customerCode);

        return CreditUsageDTO.builder()
                .customerCode(customerCode)
                .approvedTotal(approved)
                .paidTotal(paid)
                .usedCredit(approved.subtract(paid))
                .build();
    }

    private BigDecimal queryScalar(String sql, Long companyId, String customerCode) {
        Object result = em.createNativeQuery(sql)
                .setParameter("cid", companyId)
                .setParameter("code", customerCode)
                .getSingleResult();
        if (result == null) return BigDecimal.ZERO;
        if (result instanceof BigDecimal bd) return bd;
        if (result instanceof Number n) return new BigDecimal(n.toString());
        return BigDecimal.ZERO;
    }
}
