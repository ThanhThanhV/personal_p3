package com.xdp.so.provider.core;

import com.xdp.lib.dto.RequestContext;
import com.xdp.so.provider.ISoTypeExtension;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.Map;
@Service
public class CoreSoTypeExtension implements ISoTypeExtension {
    @Override public String getModuleCode() { return "CORE"; }
    @Override public void afterSave(RequestContext c, String soTypeCode, Map<String, Object> d) {}
    @Override public Map<String, Object> loadExtraFields(RequestContext c, String soTypeCode) { return Map.of(); }
    @Override public void validateItemCategory(RequestContext c, String soTypeCode, Collection<Long> catIds) {}
}
