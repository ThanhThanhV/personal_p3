package com.xdp.so.provider.stavian;

import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.so.dto.SoHeaderDTO;
import com.xdp.so.provider.ISoHeaderExtension;
import com.xdp.so.stavian.service.StaSoHeaderExtService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
@RequiredArgsConstructor
public class StavianSoHeaderExtension implements ISoHeaderExtension {

    final StaSoHeaderExtService staSoHeaderExtService;

    @Override
    public String getModuleCode() {
        return "STAVIAN";
    }

    @Override
    public void validate(RequestContext context, SoHeaderDTO header, Map<String, Object> extData) {
        // FR-007 BRU-002: incotermTermCode phải thuộc incotermVersionCode đã chọn
        String versionId = (String) extData.get("incotermVersionCode");
        String termId = (String) extData.get("incotermTermCode");
        if (termId != null && !staSoHeaderExtService.isTermBelongToVersion(termId, versionId)) {
            throw new BusinessException("Điều khoản thương mại không thuộc phiên bản Incoterm đã chọn");
        }
    }

    @Override
    public void afterSave(RequestContext context, SoHeaderDTO header, Map<String, Object> extData) {
        staSoHeaderExtService.upsert(context, header.getId(), extData);
    }

    @Override
    public Map<String, Object> loadExtraFields(RequestContext context, Long soHeaderId) {
        return staSoHeaderExtService.findExtraFieldsAsMap(context, soHeaderId);
    }

    @Override
    public void afterCancel(RequestContext context, Long soHeaderId, Integer status) {
        staSoHeaderExtService.cancel(context, soHeaderId, status);
    }
}
