package com.xdp.so.factory;

import com.xdp.lib.exceptions.BusinessException;
import com.xdp.so.provider.ISoTransactionExtension;
import com.xdp.so.provider.SoModuleResolver;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class SoTransactionExtensionFactory {

    final List<ISoTransactionExtension> extensions;
    final SoModuleResolver resolver;

    private final Map<String, ISoTransactionExtension> byCode = new ConcurrentHashMap<>();

    @EventListener(ApplicationReadyEvent.class)
    public void init() {
        extensions.forEach(ext -> byCode.put(ext.getModuleCode(), ext));
    }

    public ISoTransactionExtension get(Long companyId) {
        String code = resolver.resolveCode(companyId);
        ISoTransactionExtension ext = byCode.get(code);
        if (ext == null) {
            throw new BusinessException("Unknown SO module: " + code);
        }
        return ext;
    }
}
