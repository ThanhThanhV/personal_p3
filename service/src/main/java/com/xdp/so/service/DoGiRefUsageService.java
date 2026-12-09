package com.xdp.so.service;

import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.md.sdk.dto.ItemDTO;
import com.xdp.md.sdk.dto.ItemExchangeDTO;
import com.xdp.so.intergration.MdItemCatalog;
import com.xdp.scm_so.sdk.dto.RefUsageSoDTO;
import com.xdp.so.model.DoTransaction;
import com.xdp.so.model.RefUsage;
import com.xdp.so.model.SoHeader;
import com.xdp.so.model.SoTransaction;
import com.xdp.so.repository.DoTransactionRepo;
import com.xdp.so.repository.RefUsageRepo;
import com.xdp.so.repository.SoHeaderRepo;
import com.xdp.so.repository.SoTransactionRepo;
import com.xdp.so.utils.ApplicationConstants;
import com.xdp.so.utils.ApplicationConstants.ValidationCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Sở hữu ref_usage từ DO sang GI lập tại Kho.
 * Kiểm tra chỉ đọc; ghi/hoàn giữ khóa các dòng DO đã duyệt theo ID tăng dần tới commit để chặn kéo vượt đồng thời.
 * Mọi nguồn DO/SO, Item và usage được nạp theo batch trước vòng tính. Vòng tính chỉ đối chiếu và quy đổi trong bộ nhớ;
 * saveAll luôn ở cuối, không ghi từng dòng hoặc gọi Inventory trong vòng lặp.
 */
@Service
@RequiredArgsConstructor
public class DoGiRefUsageService {

    public static final String SOURCE_TYPE = "DO";
    public static final String TARGET_TYPE = "INV-GI";

    private final DoTransactionRepo sources;
    private final RefUsageRepo usages;
    private final MdItemCatalog items;
    private final SoTransactionRepo soTransactions;
    private final SoHeaderRepo soHeaders;

    /** Lưu/gửi duyệt GI: trả snapshot chuẩn hóa, không tạo usage hoặc giữ khóa ghi của DO. */
    @Transactional(readOnly = true)
    public List<RefUsageSoDTO> validateDoGiUsages(RequestContext context, List<RefUsageSoDTO> requests) {
        return prepareDoGiUsageSnapshot(context, requests, false).requests();
    }

    /** Phê duyệt GI: kiểm lại dưới khóa rồi upsert lượng tuyệt đối, retry cùng business key/lượng là no-op. */
    @Transactional
    public void recordDoGiUsages(RequestContext context, List<RefUsageSoDTO> requests) {
        DoGiUsageSnapshot snapshot = prepareDoGiUsageSnapshot(context, requests, true);
        List<RefUsage> changes = new ArrayList<>();
        for (RefUsageSoDTO request : snapshot.requests()) {
            RefUsage existing = snapshot.existing().get(request.buildUsageKey());
            if (existing != null && safe(existing.getBaseQuantity()).signum() > 0) {
                // Retry cùng payload là no-op; không ghi đè lượng của lần ghi sổ đã thành công.
                if (existing.getBaseQuantity().compareTo(request.getBaseQuantity()) != 0
                        || !Objects.equals(existing.getBaseUnit(), request.getBaseUnit())) {
                    throw new BusinessException(ValidationCode.ref_usage_validate_exists_data_with_key,
                            request.getTargetCode());
                }
                continue;
            }
            if (existing == null) {
                changes.add(RefUsage.of(context, request));
            } else {
                existing.update(context, request);
                changes.add(existing);
            }
        }

        // Chỉ ghi một batch sau khi toàn bộ dòng hợp lệ; lỗi bất kỳ dòng nào rollback toàn giao dịch SO.
        if (!changes.isEmpty()) {
            usages.saveAll(changes);
        }
    }

    /**
     * Bù khi transaction Kho rollback xác định sau khi đã gửi record.
     * Chỉ xóa lượng đúng snapshot GI đó; release lặp không trừ lần hai, payload khác lượng phải báo lỗi đối soát.
     */
    @Transactional
    public void releaseDoGiUsages(RequestContext context, List<RefUsageSoDTO> requests) {
        Set<Long> ids = validateDoGiUsageRequests(requests);
        sources.lockApprovedDoSources(context.getCompanyId(), ids);
        Set<String> sourceCodes = requests.stream().map(RefUsageSoDTO::getSourceCode).collect(Collectors.toSet());
        Set<String> targetCodes = requests.stream().map(RefUsageSoDTO::getTargetCode).collect(Collectors.toSet());
        Set<Long> targetIds = requests.stream().map(RefUsageSoDTO::getTargetTransId).collect(Collectors.toSet());
        Map<String, RefUsage> existing;
        try (Stream<RefUsage> stream = usages.streamDoGiUsagesByTargets(
                context.getCompanyId(), sourceCodes, ids, targetCodes, targetIds)) {
            existing = stream.collect(Collectors.toMap(RefUsage::buildUsageKey, Function.identity()));
        }

        List<RefUsage> changes = new ArrayList<>();
        for (RefUsageSoDTO request : requests) {
            RefUsage usage = existing.get(request.buildUsageKey());
            if (usage == null || safe(usage.getBaseQuantity()).signum() == 0) {
                continue;
            }
            // Chỉ hoàn đúng snapshot đã ghi của GI này. Không trừ delta hoặc chạm usage của GI khác.
            if (!Objects.equals(request.getBaseUnit(), usage.getBaseUnit())
                    || request.getBaseQuantity() == null
                    || request.getBaseQuantity().compareTo(usage.getBaseQuantity()) != 0) {
                throw new BusinessException(ValidationCode.ref_usage_validate_exists_data_with_key,
                        request.getTargetCode());
            }
            usage.setQuantity(BigDecimal.ZERO);
            usage.setBaseQuantity(BigDecimal.ZERO);
            usage.setUpdateBy(context.getRequester());
            usage.setModifiedDate(context.getRequestTime());
            changes.add(usage);
        }

        if (!changes.isEmpty()) {
            usages.saveAll(changes);
        }
    }

    private record DoGiUsageSnapshot(List<RefUsageSoDTO> requests, Map<String, RefUsage> existing) {
    }

    /**
     * Tách nạp batch và tính toán: có khóa khi record, không khóa ghi khi chỉ kiểm.
     * Loại usage đúng business key trong request khỏi phần đã dùng, rồi cộng lại toàn bộ nhu cầu của batch;
     * nhờ đó GI retry hoặc GI nháp mà Inventory gửi kèm không bị tính hai lần.
     * Nhu cầu đầu vào theo unit GI, kiểm vượt bằng baseUnit Item; quantity/unit lưu usage phải quay về đơn vị DO
     * để search-for-ref trừ đúng. Validate không giữ nguồn; record giữ khóa DO đến commit và kiểm lại ảnh mới.
     */
    private DoGiUsageSnapshot prepareDoGiUsageSnapshot(RequestContext context, List<RefUsageSoDTO> requests,
                                                       boolean lock) {
        Set<Long> ids = validateDoGiUsageRequests(requests);
        Set<Long> itemIds = new HashSet<>();
        Set<Long> soIds = new HashSet<>();
        Map<Long, DoTransaction> documents;

        // Cùng cursor lập map DO và gom Item/SO; không quét lại danh sách DO cho từng nhóm ID.
        try (Stream<DoTransaction> stream = lock
                ? sources.lockApprovedDoSources(context.getCompanyId(), ids).stream()
                : sources.streamApprovedDoSources(context.getCompanyId(), ids)) {
            documents = stream.peek(source -> {
                itemIds.add(source.getItemId());
                if (source.getRefId() != null) {
                    soIds.add(source.getRefId());
                }
            }).collect(Collectors.toMap(DoTransaction::getId, Function.identity()));
        }

        Map<Long, ItemDTO> catalog = itemIds.isEmpty() ? Map.of() : items.activeItemsWithDetailsByIds(context, itemIds);
        Map<Long, SoTransaction> soRows = new HashMap<>();
        Map<Long, SoHeader> soDocuments = new HashMap<>();
        if (!soIds.isEmpty()) {
            Set<Long> soHeaderIds = new HashSet<>();
            try (Stream<SoTransaction> stream = soTransactions.findByCompanyIdAndIdIn(context.getCompanyId(), soIds)) {
                soRows = stream.peek(row -> soHeaderIds.add(row.getHeaderId()))
                        .collect(Collectors.toMap(SoTransaction::getId, Function.identity()));
            }
            if (!soHeaderIds.isEmpty()) {
                try (Stream<SoHeader> stream = soHeaders.findByCompanyIdAndIdIn(context.getCompanyId(), soHeaderIds)) {
                    soDocuments = stream.collect(Collectors.toMap(SoHeader::getId, Function.identity()));
                }
            }
        }

        Set<String> sourceCodes = requests.stream().map(RefUsageSoDTO::getSourceCode).collect(Collectors.toSet());
        Map<String, RefUsage> existing = new HashMap<>();
        Map<Long, BigDecimal> used = new HashMap<>();
        Set<String> ownKeys = requests.stream().map(RefUsageSoDTO::buildUsageKey).collect(Collectors.toSet());
        try (Stream<RefUsage> stream = usages.streamDoGiUsagesBySources(context.getCompanyId(), sourceCodes, ids)) {
            stream.forEach(usage -> {
                existing.put(usage.buildUsageKey(), usage);
                if (!ownKeys.contains(usage.buildUsageKey())) {
                    used.merge(usage.getSourceTransId(), safe(usage.getBaseQuantity()), BigDecimal::add);
                }
            });
        }

        // Từ đây không DB/API: đối chiếu DO–SO, chặn vị trí, cộng nhu cầu cùng DO rồi tạo snapshot usage.
        Map<Long, BigDecimal> demand = new HashMap<>();
        List<RefUsageSoDTO> normalized = new ArrayList<>();
        for (RefUsageSoDTO request : requests) {
            DoTransaction source = documents.get(request.getSourceTransId());
            ItemDTO item = source == null ? null : catalog.get(source.getItemId());
            if (source == null || item == null || !Objects.equals(source.getHeaderCode(), request.getSourceCode())
                    || !Objects.equals(item.getCode(), request.getTargetItemCode())) {
                throw new BusinessException(ValidationCode.ref_usage_validate_not_found_source_with_key,
                        request.getSourceCode());
            }

            if (source.getRefId() == null && (StringUtils.hasText(source.getRefCode())
                    || StringUtils.hasText(source.getRefHeaderCode()))) {
                throw new BusinessException(ValidationCode.ref_usage_validate_not_found_source_with_key,
                        source.getHeaderCode() + " / SO " + source.getRefHeaderCode() + " / " + item.getCode());
            }

            SoTransaction so = source.getRefId() == null ? null : soRows.get(source.getRefId());
            if (source.getRefId() != null) {
                SoHeader order = so == null ? null : soDocuments.get(so.getHeaderId());
                if (so == null || order == null
                        || !Objects.equals(order.getStatus(), ApplicationConstants.STATUS_APPROVED)
                        || !Objects.equals(so.getStatus(), ApplicationConstants.ENTITY_ACTIVE)
                        || !Objects.equals(order.getCode(), source.getRefHeaderCode())
                        || !Objects.equals(so.getItemId(), source.getItemId())
                        || !Objects.equals(so.getSiteId(), source.getSiteId())
                        || !Objects.equals(so.getWarehouseId(), source.getWarehouseId())) {
                    throw new BusinessException(ValidationCode.ref_usage_validate_not_found_source_with_key,
                            source.getHeaderCode() + " / SO " + source.getRefHeaderCode() + " / " + item.getCode());
                }
            }

            if (source.getLocationId() != null || (so != null && so.getLocationId() != null)) {
                throw new BusinessException(ValidationCode.ref_usage_inventory_location_not_supported,
                        item.getCode(), item.getName(), source.getHeaderCode(),
                        StringUtils.hasText(source.getRefHeaderCode()) ? source.getRefHeaderCode() : "—",
                        request.getTargetCode(), source.getLocationId() != null ? SOURCE_TYPE : "SO");
            }

            Map<String, BigDecimal> converted = convertAll(item, request.getUnit(), request.getQuantity());
            BigDecimal base = converted.get(item.getUnit());
            BigDecimal sourceRate = convertAll(item, source.getUnit(), BigDecimal.ONE).get(item.getUnit());
            if (base == null || sourceRate == null || sourceRate.signum() <= 0 || base.signum() <= 0) {
                throw new BusinessException(ValidationCode.ref_usage_validate_not_found_item_exchange);
            }

            BigDecimal sourceQuantity;
            try {
                // Không làm tròn ngầm lượng source: search DO trừ theo đúng đơn vị DO đã lưu.
                sourceQuantity = base.divide(sourceRate);
            } catch (ArithmeticException exception) {
                throw new BusinessException(ValidationCode.ref_usage_validate_not_found_item_exchange);
            }

            BigDecimal limit = source.getQuantity().multiply(sourceRate);
            BigDecimal requested = demand.merge(source.getId(), base, BigDecimal::add);
            BigDecimal remaining = limit.subtract(used.getOrDefault(source.getId(), BigDecimal.ZERO));
            if (requested.compareTo(remaining) > 0) {
                throw new BusinessException(ValidationCode.ref_usage_validate_check_value_remain_quantity,
                        SOURCE_TYPE, request.getSourceCode() + " / " + source.getCode() + " / "
                        + item.getCode() + " - " + item.getName(), item.getUnit(), remaining, requested);
            }

            // quantity/unit của ref_usage phải là đơn vị DO để search-for-ref trừ đúng lượng.
            normalized.add(RefUsageSoDTO.builder().sourceType(SOURCE_TYPE).sourceCode(request.getSourceCode())
                    .sourceTransId(source.getId()).targetType(TARGET_TYPE).targetCode(request.getTargetCode())
                    .targetTransId(request.getTargetTransId()).targetItemCode(item.getCode())
                    .quantity(sourceQuantity).unit(source.getUnit()).baseQuantity(base).baseUnit(item.getUnit())
                    .remainQuantity(remaining).build());
        }
        return new DoGiUsageSnapshot(normalized, existing);
    }

    /**
     * Quy đổi theo đồ thị exchange của MD Item. Giữ chiều fromUnit -> toUnit nhân rate,
     * chiều ngược lại chia rate; duyệt bắc cầu để hỗ trợ các đơn vị quy đổi qua trung gian.
     */
    private Map<String, BigDecimal> convertAll(ItemDTO item, String unit, BigDecimal quantity) {
        Map<String, BigDecimal> converted = new HashMap<>();
        if (!StringUtils.hasText(unit) || quantity == null) {
            return converted;
        }
        converted.put(unit, quantity);
        List<ItemExchangeDTO> exchanges = item.getExchanges();
        if (exchanges == null || exchanges.isEmpty()) {
            return converted;
        }

        boolean changed;
        do {
            changed = false;
            for (ItemExchangeDTO exchange : exchanges) {
                if (exchange == null || !Objects.equals(exchange.getStatus(), ApplicationConstants.ENTITY_ACTIVE)
                        || !StringUtils.hasText(exchange.getFromUnit())
                        || !StringUtils.hasText(exchange.getToUnit()) || exchange.getRate() == null
                        || exchange.getRate().signum() <= 0) {
                    continue;
                }
                BigDecimal fromValue = converted.get(exchange.getFromUnit());
                if (fromValue != null && !converted.containsKey(exchange.getToUnit())) {
                    converted.put(exchange.getToUnit(), fromValue.multiply(exchange.getRate()));
                    changed = true;
                }
                BigDecimal toValue = converted.get(exchange.getToUnit());
                if (toValue != null && !converted.containsKey(exchange.getFromUnit())) {
                    converted.put(exchange.getFromUnit(), toValue.divide(exchange.getRate(), MathContext.DECIMAL128));
                    changed = true;
                }
            }
        } while (changed);
        return converted;
    }

    /** Giới hạn batch và khóa nghiệp vụ trước khi nạp nguồn; mọi quantity phải dương, không bỏ qua dòng lỗi. */
    private Set<Long> validateDoGiUsageRequests(List<RefUsageSoDTO> requests) {
        if (requests == null || requests.isEmpty() || requests.size() > 10000) {
            throw new BusinessException(ValidationCode.request_required);
        }
        Set<Long> ids = new HashSet<>();
        Set<String> keys = new HashSet<>();
        for (RefUsageSoDTO request : requests) {
            if (request == null || !SOURCE_TYPE.equals(request.getSourceType())
                    || !TARGET_TYPE.equals(request.getTargetType()) || request.getSourceTransId() == null
                    || request.getSourceTransId() <= 0 || request.getTargetTransId() == null
                    || request.getTargetTransId() <= 0 || !StringUtils.hasText(request.getSourceCode())
                    || !StringUtils.hasText(request.getTargetCode())
                    || !StringUtils.hasText(request.getTargetItemCode())
                    || !StringUtils.hasText(request.getUnit()) || request.getQuantity() == null
                    || request.getQuantity().signum() <= 0 || !keys.add(request.buildUsageKey())) {
                throw new BusinessException(ValidationCode.request_required);
            }
            ids.add(request.getSourceTransId());
        }
        return ids;
    }

    private static BigDecimal safe(BigDecimal quantity) {
        return quantity == null ? BigDecimal.ZERO : quantity;
    }
}
