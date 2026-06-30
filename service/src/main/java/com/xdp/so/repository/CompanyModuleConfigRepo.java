package com.xdp.so.repository;

import com.xdp.so.model.CompanyModuleConfig;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CompanyModuleConfigRepo extends JpaRepository<CompanyModuleConfig, Long> {
    Optional<CompanyModuleConfig> findByCompanyId(Long companyId);
}