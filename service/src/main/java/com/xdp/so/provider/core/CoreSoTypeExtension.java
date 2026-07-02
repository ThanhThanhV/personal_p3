package com.xdp.so.provider.core;

import com.xdp.lib.dto.RequestContext;
import com.xdp.so.provider.ISoTypeExtension;
import org.springframework.stereotype.Service;

import java.util.Map;
@Service
public class CoreSoTypeExtension implements ISoTypeExtension {
    @Override public String getModuleCode() { return "CORE"; }
    @Override public void afterSave(RequestContext c, Long id, Map<String, Object> d) {}
    @Override public Map<String, Object> loadExtraFields(RequestContext c, Long id) { return Map.of(); }
    @Override public void validateItemCategory(RequestContext c, Long soTypeId, Long catId) {}
}
