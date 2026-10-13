package com.xdp.so.repository;

import com.xdp.so.model.DoTransportInfo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DoTransportInfoRepo extends JpaRepository<DoTransportInfo, Long> {
    Optional<DoTransportInfo> findByCompanyIdAndDoHeaderId(Long companyId, Long doHeaderId);
}
