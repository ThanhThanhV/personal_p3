package com.xdp.so.factory;

import com.xdp.lib.exceptions.BusinessException;
import com.xdp.so.provider.ISoTypeExtension;
import com.xdp.so.provider.SoModuleResolver;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
@Service @RequiredArgsConstructor
public class SoTypeExtensionFactory {
    final List<ISoTypeExtension> extensions;
    final SoModuleResolver resolver;          // đã có sẵn, dùng chung
    private final Map<String, ISoTypeExtension> byCode = new ConcurrentHashMap<>();

    @EventListener(ApplicationReadyEvent.class)
    public void init() { extensions.forEach(e -> byCode.put(e.getModuleCode(), e)); }

    public ISoTypeExtension get(Long companyId) {
        String code = resolver.resolveCode(companyId);
        ISoTypeExtension ext = byCode.get(code);
        if (ext == null) throw new BusinessException("Unknown SO module: " + code);
        return ext;
    }
}
