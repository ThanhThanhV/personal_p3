package com.xdp.so.provider.core;

import com.xdp.lib.dto.RequestContext;
import com.xdp.so.dto.SoHeaderDTO;
import com.xdp.so.provider.ISoHeaderExtension;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class CoreSoHeaderExtension implements ISoHeaderExtension {

    @Override
    public String getModuleCode() {
        return "CORE";
    }

    @Override
    public void validate(RequestContext context, SoHeaderDTO header, Map<String, Object> extData) {
        // No op
    }

    @Override
    public void afterSave(RequestContext context, SoHeaderDTO header, Map<String, Object> extData) {
        // No op
    }

    @Override
    public Map<String, Object> loadExtraFields(RequestContext context, Long soHeaderId) {
        return Map.of();
    }

    @Override
    public void afterCancel(RequestContext context, Long soHeaderId, Integer status) {
        // No op
    }
}
