package com.xdp.so.repository;

import com.xdp.so.model.DoDeliveryInfo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DoDeliveryInfoRepo extends JpaRepository<DoDeliveryInfo, Long> {
    List<DoDeliveryInfo> findByCompanyIdAndDoHeaderIdOrderByLineNoAscCreateDateAsc(Long companyId, Long doHeaderId);
}
