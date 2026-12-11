package com.xdp.so.provider.stavian;

import com.xdp.lib.dto.RequestContext;
import com.xdp.md.sdk.dto.SiteDTO;
import com.xdp.scm_inv.sdk.dto.InfoMessageDTO;
import com.xdp.so.dto.SoHeaderDTO;
import com.xdp.so.dto.SoTransactionDTO;
import com.xdp.so.intergration.MdStorageCatalog;
import com.xdp.so.provider.ISoTransactionExtension;
import com.xdp.so.stavian.service.StaSoTransactionExtService;
import com.xdp.so.utils.ApplicationConstants;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static com.xdp.so.utils.ValidateUtils.handleInfoMessages;

@Service
@RequiredArgsConstructor
public class StavianSoTransactionExtension implements ISoTransactionExtension {

    final StaSoTransactionExtService staSoTransactionExtService;
    final MdStorageCatalog mdStorageCatalog;

    @Override
    public String getModuleCode() {
        return "STAVIAN";
    }

    @Override
    public void validateAll(RequestContext context, SoHeaderDTO header, List<SoTransactionDTO> transactions, boolean showError, Map<Long, List<InfoMessageDTO>> infoMessages) {
        if (header != null && header.isTrustedCrmSource()) {
            return; // Nới kiểm tra lotId ở site bắt buộc lô cho đơn nguồn CRM đã xác thực
        }
        validateAll(context, transactions, showError, infoMessages);
    }

    @Override
    public void validateAll(RequestContext context, List<SoTransactionDTO> transactions, boolean showError, Map<Long, List<InfoMessageDTO>> infoMessages) {
        if (transactions == null || transactions.isEmpty()) {
            return;
        }

        Set<String> siteCodes = transactions.stream()
                .map(SoTransactionDTO::getSiteCode)
                .filter(ObjectUtils::isNotEmpty)
                .collect(Collectors.toSet());
        if (siteCodes.isEmpty()) {
            return;
        }

        // 1 lời gọi cho cả batch — tránh N+1 khi tra cứu Site theo từng dòng
        Set<String> lotRequiredSiteCodes = mdStorageCatalog.sitesByCodes(context, siteCodes).values().stream()
                .filter(site -> Boolean.TRUE.equals(site.getLotRequired()))
                .map(SiteDTO::getCode)
                .collect(Collectors.toSet());
        if (lotRequiredSiteCodes.isEmpty()) {
            return;
        }

        for (SoTransactionDTO transaction : transactions) {
            String siteCode = transaction.getSiteCode() == null ? null : transaction.getSiteCode().trim();
            if (siteCode == null || !lotRequiredSiteCodes.contains(siteCode)) {
                continue;
            }
            Object lotNo = transaction.getExtData().get("lotId");
            boolean blank = lotNo == null || (lotNo instanceof String s && s.isBlank());
            if (blank) {
                handleInfoMessages(showError, infoMessages, transaction.getId(), "lotId",
                        ApplicationConstants.ValidationCode.so_transaction_not_blank_lot_no);
            }
        }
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
