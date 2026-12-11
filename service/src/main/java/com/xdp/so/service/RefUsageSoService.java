package com.xdp.so.service;

import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.md.sdk.dto.ItemDTO;
import com.xdp.scm_so.sdk.dto.RefUsageSoDTO;
import com.xdp.so.intergration.MdItemCatalog;
import com.xdp.so.model.DoTransaction;
import com.xdp.so.model.RefUsage;
import com.xdp.so.model.SoTransaction;
import com.xdp.so.repository.DoTransactionRepo;
import com.xdp.so.repository.RefUsageRepo;
import com.xdp.so.repository.SoTransactionRepo;
import com.xdp.so.utils.ApplicationConstants;
import com.xdp.so.utils.ApplicationConstants.BusinessType;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static com.xdp.so.utils.ApplicationConstants.EPSILON_BD;

@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = lombok.AccessLevel.PRIVATE)
public class RefUsageSoService {

    final RefUsageRepo refUsageRepo;
    final SoTransactionRepo soTransactionRepo;
    final DoTransactionRepo doTransactionRepo;

    final MdItemCatalog mdItemCatalog;

    record SourceKey(String type, String code, Long transId) {
    }

    record ItemMaps(Map<Long, ItemDTO> itemById, Map<String, ItemDTO> itemByCode
    ) {
    }

    @Getter
    @AllArgsConstructor
    static class SourceInfo {
        String sourceType;
        String sourceCode;
        Long sourceTransId;

        String itemCode;
        BigDecimal baseQuantity;
        String baseUnit;
    }

    private SourceKey buildSourceKey(RefUsage usage) {
        return new SourceKey(
                usage.getSourceType(),
                usage.getSourceCode(),
                usage.getSourceTransId()
        );
    }

    @Transactional
    public void processSave(RequestContext context, List<RefUsageSoDTO> DTOs) {
        if (ObjectUtils.isEmpty(DTOs)) {
            return;
        }

        // Nhom theo Source
        Map<SourceKey, List<RefUsageSoDTO>> grouped = DTOs.stream()
                .collect(Collectors.groupingBy(dto ->
                        new SourceKey(dto.getSourceType(), dto.getSourceCode(), dto.getSourceTransId())
                ));

        // Validate
        Map<String, RefUsage> existingUsageMap = validateAndLoadUsages(context, DTOs);

        // Load tong da dung
        Map<SourceKey, BigDecimal> usedMap = loadUsedQuantity(context, DTOs);

        // Load du lieu nguon
        Map<SourceKey, SourceInfo> sourceMap = loadSourceInfo(context, grouped.keySet());

        // Load du lieu Item
        ItemMaps itemMaps = loadTargetItems(context, DTOs);

        // Validate
        for (var entry : grouped.entrySet()) {
            SourceKey key = entry.getKey();
            List<RefUsageSoDTO> list = entry.getValue();

            SourceInfo source = sourceMap.get(key);
            if (ObjectUtils.isEmpty(source)) {
                throw new BusinessException(ApplicationConstants.ValidationCode.ref_usage_validate_not_found_source_with_key, key);
            }

            BigDecimal used = usedMap.getOrDefault(key, BigDecimal.ZERO);
            BigDecimal requestBase = BigDecimal.ZERO;

            for (RefUsageSoDTO dto : list) {
                ItemDTO itemDTO = resolveTargetItem(dto, itemMaps);
                convertDTOToBase(dto, itemDTO);

                requestBase = requestBase.add(dto.getBaseQuantity());
            }

            BigDecimal remain = source.getBaseQuantity().subtract(used);

            if (requestBase.compareTo(remain.add(EPSILON_BD)) > 0) {
                throw new BusinessException(
                        ApplicationConstants.ValidationCode.ref_usage_validate_check_value_remain_quantity,
                        key.type(),
                        key.code(),
                        source.getBaseUnit(),
                        remain,
                        requestBase
                );
            }
        }

        // Luu du lieu
        List<RefUsage> entities =
                DTOs.stream()
                        .map(dto -> {
                            String key = dto.buildUsageKey();
                            RefUsage existing = existingUsageMap.get(key);
                            if (ObjectUtils.isNotEmpty(existing)) {
                                existing.update(context, dto);
                                return existing;
                            }
                            return RefUsage.of(context, dto);
                        })
                        .toList();

        refUsageRepo.saveAll(entities);
    }

    @Transactional
    public void processCancel(RequestContext context, List<RefUsageSoDTO> DTOs) {
        if (ObjectUtils.isEmpty(DTOs)) {
            return;
        }

        Map<SourceKey, List<RefUsageSoDTO>> grouped = DTOs.stream()
                .collect(Collectors.groupingBy(dto ->
                        new SourceKey(dto.getSourceType(), dto.getSourceCode(), dto.getSourceTransId())
                ));

        Map<SourceKey, SourceInfo> sourceMap = loadSourceInfo(context, grouped.keySet());

        ItemMaps itemMaps = loadTargetItems(context, DTOs);

        Map<String, RefUsage> usageMap = loadActiveRefUsage(context, DTOs);

        // Cancel
        for (RefUsageSoDTO dto : DTOs) {
            String key = dto.buildUsageKey();

            RefUsage usage = usageMap.get(key);
            if (ObjectUtils.isEmpty(usage)) {
                throw new BusinessException(ApplicationConstants.ValidationCode.ref_usage_validate_not_found, key);
            }

            ItemDTO item = resolveTargetItem(dto, itemMaps);

            Map<String, BigDecimal> exchange = MdItemCatalog.convertAll(item, dto.getUnit(), dto.getQuantity());

            BigDecimal cancelBaseQuantity = exchange.getOrDefault(usage.getBaseUnit(), BigDecimal.ZERO);
            BigDecimal remain = usage.getBaseQuantity().subtract(cancelBaseQuantity);

            if (remain.compareTo(EPSILON_BD.negate()) < 0) {
                throw new BusinessException(
                        ApplicationConstants.ValidationCode.ref_usage_validate_check_value_cancel_overflow,
                        key,
                        cancelBaseQuantity,
                        usage.getBaseQuantity()
                );
            }

            usage.setBaseQuantity(remain.max(BigDecimal.ZERO));

            usage.setQuantity(
                    usage.getQuantity().subtract(dto.getQuantity())
            );
        }

        // Check Total
        Map<SourceKey, BigDecimal> totalUsageBySource = new HashMap<>();

        for (RefUsage usage : usageMap.values()) {
            SourceKey sourceKey = buildSourceKey(usage);
            totalUsageBySource.merge(sourceKey, usage.getBaseQuantity(), BigDecimal::add);
        }

        for (Map.Entry<SourceKey, BigDecimal> entry : totalUsageBySource.entrySet()) {
            SourceInfo source = sourceMap.get(entry.getKey());
            if (ObjectUtils.isEmpty(source)) continue;

            if (entry.getValue().compareTo(
                    source.getBaseQuantity().add(EPSILON_BD)
            ) > 0) {
                throw new BusinessException(
                        ApplicationConstants.ValidationCode.ref_usage_validate_check_value_cancel_overflow,
                        entry.getKey(),
                        entry.getValue(),
                        source.getBaseQuantity()
                );
            }
        }

        refUsageRepo.saveAll(usageMap.values());
    }

    /*@Transactional
    public void processCancel(RequestContext context, List<RefUsageSoDTO> DTOs) {
        if (ObjectUtils.isEmpty(DTOs)) {
            return;
        }

        // Load target item
        ItemMaps itemMaps = loadTargetItems(context, DTOs);

        // Load ref_usage goc
        Map<String, RefUsage> usageMap = loadActiveRefUsage(context, DTOs);

        // Cancel tung DTO
        for (RefUsageSoDTO dto : DTOs) {
            String key = dto.buildUsageKey();

            RefUsage usage = usageMap.get(key);
            if (ObjectUtils.isEmpty(usage)) {
                throw new BusinessException(ApplicationConstants.ValidationCode.ref_usage_validate_not_found, key);
            }

            ItemDTO item = resolveTargetItem(dto, itemMaps);

            // convert rollback quantity → base
            Map<String, Double> exchange = UnitConverter.convertAll(item, dto.getUnit(), dto.getQuantity());

            double cancelBaseQuantity = exchange.getOrDefault(usage.getBaseUnit(), 0.0);
            double remain = usage.getBaseQuantity() - cancelBaseQuantity;

            if (remain < -EPSILON) {
                throw new BusinessException(
                        ApplicationConstants.ValidationCode.ref_usage_validate_check_value_cancel_overflow,
                        key,
                        cancelBaseQuantity,
                        usage.getBaseQuantity()
                );
            }

            // Update usage
            usage.setBaseQuantity(Math.max(0, remain));
            usage.setQuantity(usage.getQuantity() - dto.getQuantity());
        }

        refUsageRepo.saveAll(usageMap.values());
    }*/

    private Map<String, RefUsage> validateAndLoadUsages(
            RequestContext context,
            List<RefUsageSoDTO> DTOs
    ) {
        Set<String> usageKeys = DTOs.stream().map(RefUsageSoDTO::buildUsageKey).collect(Collectors.toSet());

        Map<String, RefUsage> usageMap = new HashMap<>();

        try (Stream<RefUsage> stream = refUsageRepo.findExistingUsageKeys(context.getCompanyId(), usageKeys)) {
            stream.forEach(usage -> {
                // Validate quantity
                if (usage.getBaseQuantity() != null
                        && usage.getBaseQuantity().compareTo(EPSILON_BD) > 0) {
                    throw new BusinessException(
                            ApplicationConstants.ValidationCode.ref_usage_validate_exists_data_with_key,
                            usage.buildUsageKey()
                    );
                }

                usageMap.put(usage.buildUsageKey(), usage);
            });
        }

        return usageMap;
    }

    private Map<SourceKey, BigDecimal> loadUsedQuantity(
            RequestContext context,
            List<RefUsageSoDTO> dtos
    ) {
        if (ObjectUtils.isEmpty(dtos)) {
            return Map.of();
        }

        Set<String> usedSourceKeys = dtos.stream()
                .map(RefUsageSoDTO::buildUsedSourceKey)
                .collect(Collectors.toSet());

        return refUsageRepo
                .findByUsedSources(context.getCompanyId(), usedSourceKeys)
                .filter(u -> u.getBaseQuantity() != null)
                .collect(Collectors.groupingBy(
                        u -> new SourceKey(
                                u.getSourceType(),
                                u.getSourceCode(),
                                u.getSourceTransId()
                        ),
                        Collectors.reducing(
                                BigDecimal.ZERO,
                                RefUsage::getBaseQuantity,
                                BigDecimal::add
                        )
                ));
    }

    private Map<String, RefUsage> loadActiveRefUsage(
            RequestContext context,
            List<RefUsageSoDTO> DTOs
    ) {
        if (ObjectUtils.isEmpty(DTOs)) {
            return Map.of();
        }

        Set<String> usedSourceKeys = DTOs.stream().map(RefUsageSoDTO::buildUsedSourceKey).collect(Collectors.toSet());

        return refUsageRepo
                .findByUsedSources(context.getCompanyId(), usedSourceKeys)
                .filter(u -> ObjectUtils.isNotEmpty(u.getBaseQuantity()))
                .collect(Collectors.toMap(
                        RefUsage::buildUsageKey,
                        Function.identity(),
                        (u1, u2) -> u1
                ));
    }

    private Map<SourceKey, SourceInfo> loadSourceInfo(
            RequestContext context,
            Set<SourceKey> keys
    ) {
        Map<SourceKey, SourceInfo> result = new HashMap<>();

        Map<String, Set<SourceKey>> grouped =
                keys.stream().collect(Collectors.groupingBy(SourceKey::type, Collectors.toSet()));

        grouped.forEach((type, typeKeys) -> {
            if (BusinessType.SO.getValue().equals(type)) {
                result.putAll(loadSoSourceInfo(context, typeKeys));
            } else if (BusinessType.DO.getValue().equals(type)) {
                result.putAll(loadDoSourceInfo(context, typeKeys));
            }
        });
        return result;
    }

    private Map<SourceKey, SourceInfo> loadSoSourceInfo(
            RequestContext context,
            Set<SourceKey> keys
    ) {
        Map<SourceKey, SourceInfo> map = new HashMap<>();

        Set<Long> transIds = keys.stream().map(SourceKey::transId).collect(Collectors.toSet());

        if (transIds.isEmpty()) return map;

        List<SoTransaction> transactions = soTransactionRepo.findByCompanyIdAndIdIn(context.getCompanyId(), transIds).toList();

        Set<Long> itemIds = transactions.stream()
                .map(SoTransaction::getItemId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Map<Long, ItemDTO> itemMap = itemIds.isEmpty()
                ? Map.of()
                : mdItemCatalog.activeItemsWithDetailsByIds(context, itemIds);

        for (SoTransaction transaction : transactions) {
            ItemDTO item = itemMap.get(transaction.getItemId());

            Map<String, BigDecimal> exchange =
                    MdItemCatalog.convertAll(item, transaction.getUnit(), transaction.getQuantity());

            String baseUnit = item.getUnit();
            BigDecimal baseQty = exchange.get(baseUnit);

            SourceKey key = new SourceKey(BusinessType.SO.getValue(), transaction.getHeaderCode(), transaction.getId());

            map.put(key,
                    new SourceInfo(
                            BusinessType.SO.getValue(),
                            transaction.getHeaderCode(),
                            transaction.getId(),
                            item.getCode(),
                            baseQty,
                            baseUnit
                    )
            );
        }
        return map;
    }

    private Map<SourceKey, SourceInfo> loadDoSourceInfo(
            RequestContext context,
            Set<SourceKey> keys
    ) {
        Map<SourceKey, SourceInfo> map = new HashMap<>();

        Set<Long> transIds = keys.stream()
                .map(SourceKey::transId)
                .collect(Collectors.toSet());

        if (transIds.isEmpty()) return map;

        List<DoTransaction> transactions = doTransactionRepo.findByCompanyIdAndIdIn(context.getCompanyId(), transIds).toList();

        Set<Long> itemIds = transactions.stream()
                .map(DoTransaction::getItemId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Map<Long, ItemDTO> itemMap = itemIds.isEmpty()
                ? Map.of()
                : mdItemCatalog.activeItemsWithDetailsByIds(context, itemIds);

        for (DoTransaction transaction : transactions) {
            ItemDTO item = itemMap.get(transaction.getItemId());

            Map<String, BigDecimal> exchange = MdItemCatalog.convertAll(item, transaction.getUnit(), transaction.getQuantity());
            String baseUnit = item.getUnit();
            BigDecimal baseQty = exchange.get(baseUnit);

            SourceKey key = new SourceKey(BusinessType.DO.getValue(), transaction.getHeaderCode(), transaction.getId());

            map.put(key,
                    new SourceInfo(
                            BusinessType.DO.getValue(),
                            transaction.getHeaderCode(),
                            transaction.getId(),
                            item.getCode(),
                            baseQty,
                            baseUnit
                    )
            );
        }
        return map;
    }

    private void convertDTOToBase(RefUsageSoDTO dto, ItemDTO itemDTO) {
        Map<String, BigDecimal> exchange = MdItemCatalog.convertAll(itemDTO, dto.getUnit(), dto.getQuantity());
        dto.setBaseUnit(itemDTO.getUnit());
        dto.setBaseQuantity(exchange.getOrDefault(itemDTO.getUnit(), BigDecimal.ZERO));
    }

    private ItemMaps loadTargetItems(RequestContext context, List<RefUsageSoDTO> DTOs) {
        Set<Long> targetItemIds =
                DTOs.stream()
                        .map(RefUsageSoDTO::getTargetItemId)
                        .filter(Objects::nonNull)
                        .collect(Collectors.toSet());

        Set<String> targetItemCodes =
                DTOs.stream()
                        .map(RefUsageSoDTO::getTargetItemCode)
                        .filter(StringUtils::hasText)
                        .collect(Collectors.toSet());

        Map<Long, ItemDTO> itemById = ObjectUtils.isEmpty(targetItemIds) ? Map.of() : mdItemCatalog.activeItemsWithDetailsByIds(context, targetItemIds);

        Map<String, ItemDTO> itemByCode = ObjectUtils.isEmpty(targetItemCodes) ? Map.of() : mdItemCatalog.itemsWithDetailsByCodes(context, targetItemCodes);

        return new ItemMaps(itemById, itemByCode);
    }


    private ItemDTO resolveTargetItem(RefUsageSoDTO dto, ItemMaps itemMaps) {
        if (ObjectUtils.isNotEmpty(dto.getTargetItemId())) {
            ItemDTO item = itemMaps.itemById.get(dto.getTargetItemId());
            if (ObjectUtils.isEmpty(item)) {
                throw new BusinessException(ApplicationConstants.ValidationCode.ref_usage_validate_not_found_item_with_id, String.valueOf(dto.getTargetItemId()));
            }
            return item;
        }

        if (StringUtils.hasText(dto.getTargetItemCode())) {
            String trimmedCode = dto.getTargetItemCode().trim();
            ItemDTO item = itemMaps.itemByCode.get(trimmedCode);
            if (ObjectUtils.isEmpty(item)) {
                throw new BusinessException(ApplicationConstants.ValidationCode.ref_usage_validate_not_found_item_with_code, dto.getTargetItemCode());
            }
            return item;
        }

        throw new BusinessException(ApplicationConstants.ValidationCode.ref_usage_validate_not_blank_target_item);
    }

}
