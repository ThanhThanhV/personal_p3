package com.xdp.so.service;

import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.scm_so.sdk.dto.RefUsageSoDTO;
import com.xdp.so.model.DoTransaction;
import com.xdp.so.model.RefUsage;
import com.xdp.so.repository.DoTransactionRepo;
import com.xdp.so.repository.RefUsageRepo;
import com.xdp.so.utils.ApplicationConstants.ValidationCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Service xử lý chuyên biệt ref_usage cho cặp DO -> AR-INVOICE (Hóa đơn bán hàng kéo Lệnh xuất DO).
 * Tách biệt hoàn toàn, không đụng chạm tới các luồng khác (DO-Kho, SO-DO, v.v.).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class DoInvoiceRefUsageService {

    public static final String SOURCE_TYPE = "DO";
    public static final String TARGET_TYPE = "AR-INVOICE";

    private final DoTransactionRepo doTransactions;
    private final RefUsageRepo refUsages;

    /**
     * Ghi nhận số lượng sử dụng khi Hóa đơn bán hàng kéo tham chiếu DO.
     * Khóa dòng DO nguồn để chống ghi vượt đồng thời (concurrency control).
     */
    @Transactional
    public void recordDoInvoiceUsages(RequestContext context, List<RefUsageSoDTO> requests) {
        if (requests == null || requests.isEmpty()) {
            return;
        }

        Set<Long> doTransIds = validateRequests(requests);

        // Khóa các dòng DO nguồn
        Map<Long, DoTransaction> sourceMap;
        try (Stream<DoTransaction> stream = doTransactions.lockApprovedDoSources(context.getCompanyId(), doTransIds).stream()) {
            sourceMap = stream.collect(Collectors.toMap(DoTransaction::getId, Function.identity()));
        }

        // Lấy các usage DO -> AR-INVOICE hiện tại của các Hóa đơn đích trong batch
        Set<String> targetCodes = requests.stream().map(RefUsageSoDTO::getTargetCode).collect(Collectors.toSet());
        Map<String, RefUsage> existingByTarget = new HashMap<>();
        try (Stream<RefUsage> stream = refUsages.streamDoInvoiceUsagesByTargets(context.getCompanyId(), doTransIds, targetCodes)) {
            existingByTarget = stream.collect(Collectors.toMap(RefUsage::buildUsageKey, Function.identity()));
        }

        // Tính tổng lượng DO đã lập hóa đơn (không tính lại các bản ghi của chính target đang update trong batch)
        Set<String> ownKeys = requests.stream().map(RefUsageSoDTO::buildUsageKey).collect(Collectors.toSet());
        Map<Long, BigDecimal> usedMap = new HashMap<>();
        try (Stream<RefUsage> stream = refUsages.streamActiveDoInvoiceUsages(context.getCompanyId(), doTransIds)) {
            stream.forEach(usage -> {
                if (!ownKeys.contains(usage.buildUsageKey())) {
                    usedMap.merge(usage.getSourceTransId(), safe(usage.getQuantity()), BigDecimal::add);
                }
            });
        }

        // Kiểm tra số lượng và chuẩn bị thực thể lưu
        Map<Long, BigDecimal> batchDemand = new HashMap<>();
        List<RefUsage> toSave = new ArrayList<>();

        for (RefUsageSoDTO req : requests) {
            DoTransaction source = sourceMap.get(req.getSourceTransId());
            if (source == null || !Objects.equals(source.getHeaderCode(), req.getSourceCode())) {
                throw new BusinessException(ValidationCode.ref_usage_validate_not_found_source_with_key,
                        req.getSourceCode());
            }

            BigDecimal totalLimit = safe(source.getQuantity());
            BigDecimal usedQty = usedMap.getOrDefault(source.getId(), BigDecimal.ZERO);
            BigDecimal remainingQty = totalLimit.subtract(usedQty);

            BigDecimal reqQty = safe(req.getQuantity());
            BigDecimal currentBatchTotal = batchDemand.merge(source.getId(), reqQty, BigDecimal::add);

            if (currentBatchTotal.compareTo(remainingQty) > 0) {
                throw new BusinessException(ValidationCode.ref_usage_validate_check_value_remain_quantity,
                        SOURCE_TYPE, req.getSourceCode() + " / " + source.getCode(),
                        source.getUnit(), remainingQty, currentBatchTotal);
            }

            // Gán đơn vị và baseQuantity chuẩn theo DO
            req.setUnit(source.getUnit());
            req.setBaseUnit(source.getUnit());
            req.setBaseQuantity(req.getQuantity());

            RefUsage existing = existingByTarget.get(req.buildUsageKey());
            if (existing != null) {
                existing.setStatus(1);
                existing.update(context, req);
                toSave.add(existing);
            } else {
                toSave.add(RefUsage.of(context, req));
            }
        }

        if (!toSave.isEmpty()) {
            refUsages.saveAll(toSave);
        }
    }

    /**
     * Hoàn trả số lượng tham chiếu DO khi Hóa đơn bị Hủy hoặc dòng DO bị xóa khỏi Hóa đơn.
     */
    @Transactional
    public void releaseDoInvoiceUsages(RequestContext context, List<RefUsageSoDTO> requests) {
        if (requests == null || requests.isEmpty()) {
            return;
        }

        Set<Long> doTransIds = validateRequests(requests);
        Set<String> targetCodes = requests.stream().map(RefUsageSoDTO::getTargetCode).collect(Collectors.toSet());

        Map<String, RefUsage> existing;
        try (Stream<RefUsage> stream = refUsages.streamDoInvoiceUsagesByTargets(context.getCompanyId(), doTransIds, targetCodes)) {
            existing = stream.collect(Collectors.toMap(RefUsage::buildUsageKey, Function.identity()));
        }

        List<RefUsage> toSave = new ArrayList<>();
        for (RefUsageSoDTO req : requests) {
            RefUsage usage = existing.get(req.buildUsageKey());
            if (usage == null || usage.getStatus() == 0 || safe(usage.getQuantity()).signum() == 0) {
                continue;
            }

            usage.setStatus(0);
            usage.setQuantity(BigDecimal.ZERO);
            usage.setBaseQuantity(BigDecimal.ZERO);
            usage.setModifiedDate(context.getRequestTime());
            usage.setUpdateBy(context.getRequester());
            toSave.add(usage);
        }

        if (!toSave.isEmpty()) {
            refUsages.saveAll(toSave);
        }
    }

    private Set<Long> validateRequests(List<RefUsageSoDTO> requests) {
        Set<Long> ids = new HashSet<>();
        for (RefUsageSoDTO req : requests) {
            if (req == null || req.getSourceTransId() == null || req.getSourceTransId() <= 0
                    || req.getTargetTransId() == null || req.getTargetTransId() <= 0
                    || !StringUtils.hasText(req.getSourceCode())
                    || !StringUtils.hasText(req.getTargetCode())
                    || req.getQuantity() == null || req.getQuantity().signum() <= 0) {
                throw new BusinessException(ValidationCode.request_required);
            }
            req.setSourceType(SOURCE_TYPE);
            req.setTargetType(TARGET_TYPE);
            ids.add(req.getSourceTransId());
        }
        return ids;
    }

    private static BigDecimal safe(BigDecimal val) {
        return val == null ? BigDecimal.ZERO : val;
    }
}

