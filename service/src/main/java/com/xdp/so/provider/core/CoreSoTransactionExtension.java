package com.xdp.so.provider.core;

import com.xdp.lib.dto.RequestContext;
import com.xdp.scm_inv.sdk.dto.InfoMessageDTO;
import com.xdp.so.dto.SoTransactionDTO;
import com.xdp.so.provider.ISoTransactionExtension;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.Map;

@Service
public class CoreSoTransactionExtension implements ISoTransactionExtension {

    @Override
    public String getModuleCode() {
        return "CORE";
    }

    @Override
    public void validateAll(RequestContext context, List<SoTransactionDTO> transactions, boolean showError, Map<Long, List<InfoMessageDTO>> infoMessages) {
        // No op
    }

    @Override
    public void afterSaveAll(RequestContext context, Long soHeaderId, List<SoTransactionDTO> transactions) {
        // No op
    }

    @Override
    public Map<Long, Map<String, Object>> loadExtraFields(RequestContext context, Collection<Long> soTransactionIds) {
        return Map.of();
    }

    @Override
    public void afterCancelAll(RequestContext context, Collection<Long> soTransactionIds) {
        // No op
    }
}
