package com.xdp.so.service;

import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.so.dto.request.CompanyModuleConfigRequest;
import com.xdp.so.factory.SoHeaderExtensionFactory;
import com.xdp.so.model.CompanyModuleConfig;
import com.xdp.so.repository.CompanyModuleConfigRepo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class CompanyModuleConfigService {

    final CompanyModuleConfigRepo repo;
    final SoHeaderExtensionFactory soHeaderExtensionFactory;

    /** Validate moduleCode lúc ghi: phải nằm trong tập module đã đăng ký (gồm "CORE"). */
    private void validateModuleCode(String moduleCode) {
        if (!soHeaderExtensionFactory.registeredCodes().contains(moduleCode)) {
            throw new BusinessException("Unknown moduleCode: " + moduleCode
                    + ". Registered: " + soHeaderExtensionFactory.registeredCodes());
        }
    }

    @Transactional
    public CompanyModuleConfig upsert(RequestContext context, CompanyModuleConfigRequest request) {
        validateModuleCode(request.getModuleCode());

        CompanyModuleConfig entity = repo.findByCompanyId(request.getCompanyId())
                .map(existing -> {
                    existing.updateModule(context, request.getModuleCode());
                    return existing;
                })
                .orElseGet(() -> CompanyModuleConfig.of(context, request.getCompanyId(), request.getModuleCode()));

        CompanyModuleConfig saved = repo.save(entity);
        log.info("company_module_config upsert companyId={} moduleCode={} by={}",
                saved.getCompanyId(), saved.getModuleCode(), context.getRequester());
        return saved;
    }

    @Transactional(readOnly = true)
    public Optional<CompanyModuleConfig> findByCompanyId(Long companyId) {
        return repo.findByCompanyId(companyId);
    }

    /** Reset về CORE = xóa dòng config; resolver tự fallback "CORE" khi không có dòng. */
    @Transactional
    public void resetToCore(RequestContext context, Long companyId) {
        repo.findByCompanyId(companyId).ifPresent(cfg -> {
            repo.delete(cfg);
            log.info("company_module_config reset->CORE companyId={} by={}", companyId, context.getRequester());
        });
    }
}
