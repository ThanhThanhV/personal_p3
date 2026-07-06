package com.xdp.so.stavian.repository;

import com.xdp.so.stavian.model.StaSoPaymentExt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface StaSoPaymentExtRepo extends JpaRepository<StaSoPaymentExt, Long> {
    Optional<StaSoPaymentExt> findByCompanyIdAndDocumentNumberAndStatus(
            Long companyId, String documentNumber, Integer status);
}
