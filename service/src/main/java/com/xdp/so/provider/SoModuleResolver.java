package com.xdp.so.provider;

import com.xdp.so.repository.CompanyModuleConfigRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SoModuleResolver {

    static final String DEFAULT_MODULE = "CORE";

    final CompanyModuleConfigRepo companyModuleConfigRepo;

    public String resolveCode(Long companyId) {
        return companyModuleConfigRepo.findByCompanyId(companyId)
                .map(c -> c.getModuleCode())
                .orElse(DEFAULT_MODULE);
    }
}
