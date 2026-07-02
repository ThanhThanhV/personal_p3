package com.xdp.so.provider.core;

import com.xdp.lib.dto.RequestContext;
import com.xdp.so.dto.SoTransactionDTO;
import com.xdp.so.provider.ISoTransactionExtension;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class CoreSoTransactionExtension implements ISoTransactionExtension {

    @Override
    public String getModuleCode() {
        return "CORE";
    }

    @Override
    public void validate(RequestContext context, SoTransactionDTO transaction, Map<String, Object> extData) {
        // No op
    }

    @Override
    public void afterSave(RequestContext context, SoTransactionDTO transaction, Map<String, Object> extData) {
        // No op
    }

    @Override
    public Map<String, Object> loadExtraFields(RequestContext context, Long soTransactionId) {
        return Map.of();
    }

    @Override
    public void afterCancel(RequestContext context, Long soTransactionId, Integer status) {
        // No op
    }
}
