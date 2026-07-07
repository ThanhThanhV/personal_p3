package com.xdp.so.stavian.repository;

import com.xdp.so.stavian.model.StaSoDeliveryExt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface StaSoDeliveryExtRepo extends JpaRepository<StaSoDeliveryExt, Long> {
    Optional<StaSoDeliveryExt> findByCompanyIdAndSapSoDocAndSapSoItemAndStatus(
            Long companyId, String sapSoDoc, Integer sapSoItem, Integer status);
}
