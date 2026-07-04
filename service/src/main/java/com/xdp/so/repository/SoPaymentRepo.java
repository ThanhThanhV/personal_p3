package com.xdp.so.repository;

import com.xdp.lib.repo.BaseRepo;
import com.xdp.so.model.SoPayment;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface SoPaymentRepo extends BaseRepo<SoPayment, Long> {
    Optional<SoPayment> findByCompanyIdAndDocumentNumberAndStatus(
            Long companyId, String documentNumber, Integer status);
}
