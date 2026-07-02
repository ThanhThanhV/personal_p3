package com.xdp.so.provider.stavian;

import com.xdp.lib.dto.RequestContext;
import com.xdp.so.dto.SoTransactionDTO;
import com.xdp.so.provider.ISoTransactionExtension;
import com.xdp.so.stavian.service.StaSoTransactionExtService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StavianSoTransactionExtension implements ISoTransactionExtension {

    final StaSoTransactionExtService staSoTransactionExtService;

    @Override
    public String getModuleCode() {
        return "STAVIAN";
    }

    @Override
    public void validate(RequestContext context, SoTransactionDTO transaction, Map<String, Object> extData) {
        // no-op ở version này — giữ chỗ cho lô/kho bắt buộc khi có dữ liệu Site/Warehouse
    }

    @Override
    public void afterSaveAll(RequestContext context, Long soHeaderId, List<SoTransactionDTO> transactions) {
        if (transactions == null || transactions.isEmpty()) {
            return;
        }
        Map<Long, Map<String, Object>> extDataByTransactionId = transactions.stream()
                .collect(Collectors.toMap(SoTransactionDTO::getId, SoTransactionDTO::getExtData));
        staSoTransactionExtService.upsertAllWithHeaderDefaults(context, soHeaderId, extDataByTransactionId);
    }

    @Override
    public Map<Long, Map<String, Object>> loadExtraFields(RequestContext context, Collection<Long> soTransactionIds) {
        return staSoTransactionExtService.findExtraFieldsAsMapBatch(context, soTransactionIds);
    }

    @Override
    public void afterCancelAll(RequestContext context, Collection<Long> soTransactionIds) {
        staSoTransactionExtService.deleteAll(context, soTransactionIds);
    }
}
