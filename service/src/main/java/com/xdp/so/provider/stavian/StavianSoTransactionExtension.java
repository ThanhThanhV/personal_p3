package com.xdp.so.provider.stavian;

import com.xdp.lib.dto.RequestContext;
import com.xdp.so.dto.SoTransactionDTO;
import com.xdp.so.provider.ISoTransactionExtension;
import com.xdp.so.stavian.service.StaSoTransactionExtService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Map;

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
    public void afterSave(RequestContext context, SoTransactionDTO transaction, Map<String, Object> extData) {
        staSoTransactionExtService.upsertWithHeaderDefaults(context, transaction.getHeaderId(), transaction.getId(), extData);
    }

    @Override
    public Map<String, Object> loadExtraFields(RequestContext context, Long soTransactionId) {
        return staSoTransactionExtService.findExtraFieldsAsMap(context, soTransactionId);
    }

    @Override
    public void afterCancel(RequestContext context, Long soTransactionId, Integer status) {
        staSoTransactionExtService.delete(context, soTransactionId);
    }
}
