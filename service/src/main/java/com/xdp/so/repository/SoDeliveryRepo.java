package com.xdp.so.repository;

import com.xdp.lib.repo.BaseRepo;
import com.xdp.so.model.SoDelivery;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface SoDeliveryRepo extends BaseRepo<SoDelivery, Long> {
    Optional<SoDelivery> findByCompanyIdAndSapSoDocAndSapSoItemAndStatus(
            Long companyId, String sapSoDoc, Integer sapSoItem, Integer status);
}
