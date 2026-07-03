package com.xdp.so.factory;

import com.xdp.lib.exceptions.BusinessException;
import com.xdp.so.provider.ISoHeaderExtension;
import com.xdp.so.provider.SoModuleResolver;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class SoHeaderExtensionFactory {

    final List<ISoHeaderExtension> extensions;
    final SoModuleResolver resolver;

    private final Map<String, ISoHeaderExtension> byCode = new ConcurrentHashMap<>();

    @EventListener(ApplicationReadyEvent.class)
    public void init() {
        extensions.forEach(ext -> byCode.put(ext.getModuleCode(), ext));
    }

    public ISoHeaderExtension get(Long companyId) {
        String code = resolver.resolveCode(companyId);
        ISoHeaderExtension ext = byCode.get(code);
        if (ext == null) {
            throw new BusinessException("Unknown SO module: " + code);
        }
        return ext;
    }

    /** Tập moduleCode đã đăng ký (gồm "CORE") — dùng để validate config lúc ghi. */
    public Set<String> registeredCodes() {
        return byCode.keySet();
    }
}
