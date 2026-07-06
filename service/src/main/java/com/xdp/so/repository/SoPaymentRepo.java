package com.xdp.so.repository;

import com.xdp.lib.repo.BaseRepo;
import com.xdp.so.model.SoPayment;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.Optional;

@Repository
public interface SoPaymentRepo extends BaseRepo<SoPayment, Long> {
    Optional<SoPayment> findByCompanyIdAndDocumentNumberAndStatus(
            Long companyId, String documentNumber, Integer status);

    @Query("""
            SELECT COALESCE(SUM(p.baseAmountDocCurrency), 0)
            FROM SoPayment p
            WHERE p.companyId = :cid
              AND p.status = 1
              AND (p.customerAccount = :customerCode OR p.accountNumber = :customerCode)
            """)
    BigDecimal sumPaidByCustomer(@Param("cid") Long companyId,
                                 @Param("customerCode") String customerCode);
}
