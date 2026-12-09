package com.xdp.so.service;

import com.xdp.lib.dto.RequestContext;
import com.xdp.md.sdk.dto.ItemDTO;
import com.xdp.so.dto.projection.InventoryUsageSummary;
import com.xdp.so.intergration.MdItemCatalog;
import com.xdp.so.dto.projection.SoDoUsageLine;
import com.xdp.so.dto.projection.SoOpenLine;
import com.xdp.so.dto.response.SoOpenDemandDTO;
import com.xdp.so.dto.search.SoOpenDemandSearch;
import com.xdp.so.repository.RefUsageRepo;
import com.xdp.so.repository.SoTransactionRepo;
import com.xdp.so.utils.ApplicationConstants;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Nhu cầu SO còn phải giao cho MRP ({@code POST /so-header/shared/open-demand}).
 * <p>
 * Dòng SO của SO đã duyệt, chưa đóng. "Đã giao" = SL đã <b>xuất kho</b> (GI) qua các DO lập từ dòng đó - DO lập rồi
 * nhưng chưa xuất thì hàng vẫn còn trong kho, vẫn là nhu cầu. Quy đổi: mỗi ref_usage SO→DO (đơn vị SO) nhân tỷ lệ
 * đã xuất của dòng DO = min(1, tổng ref_usage DO→INV-GI / SL dòng DO) - cùng nguồn với remainingInfo của DO.
 */
@Service
@RequiredArgsConstructor
public class SoOpenDemandService {

    private static final int CHUNK = 1000;
    private static final Set<Long> NONE = Set.of(-1L);

    private final SoTransactionRepo soTransactionRepo;
    private final RefUsageRepo refUsageRepo;
    private final MdItemCatalog mdItemCatalog;

    @Transactional(readOnly = true)
    public List<SoOpenDemandDTO> findOpenDemand(RequestContext context, SoOpenDemandSearch search) {
        Long cid = context.getCompanyId();
        SoOpenDemandSearch filter = search == null ? new SoOpenDemandSearch() : search;

        boolean allItems = filter.getItemCodes() == null || filter.getItemCodes().isEmpty();
        Set<Long> itemIds = NONE;
        if (!allItems) {
            itemIds = mdItemCatalog.itemsByCodes(context, filter.getItemCodes()).values().stream()
                    .map(ItemDTO::getId).filter(Objects::nonNull).collect(Collectors.toSet());
            if (itemIds.isEmpty()) {
                return List.of();
            }
        }
        boolean allSites = filter.getSiteIds() == null || filter.getSiteIds().isEmpty();
        Set<Long> siteIds = allSites ? NONE : filter.getSiteIds();

        List<SoOpenLine> lines = soTransactionRepo.findOpenDemandLines(cid, ApplicationConstants.STATUS_APPROVED,
                        allItems, itemIds, allSites, siteIds).stream()
                .filter(line -> filter.getToDeliveryDate() == null || deliveryDate(line) == null
                        || !deliveryDate(line).isAfter(filter.getToDeliveryDate()))
                .toList();
        if (lines.isEmpty()) {
            return List.of();
        }

        Map<Long, List<SoDoUsageLine>> usagesBySoLine = chunks(lines.stream().map(SoOpenLine::soTransactionId).toList())
                .flatMap(ids -> refUsageRepo.findSoDoUsages(cid, ids).stream())
                .collect(Collectors.groupingBy(SoDoUsageLine::soTransactionId));
        Map<Long, BigDecimal> issuedByDoLine = issuedByDoLine(cid, usagesBySoLine.values().stream().flatMap(List::stream).toList());

        Set<Long> resultItemIds = lines.stream().map(SoOpenLine::itemId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, ItemDTO> itemById = resultItemIds.isEmpty() ? Map.of() : mdItemCatalog.itemsByIds(context, resultItemIds);

        List<SoOpenDemandDTO> result = new ArrayList<>();
        for (SoOpenLine line : lines) {
            BigDecimal quantity = nvl(line.quantity());
            BigDecimal ordered = BigDecimal.ZERO;
            BigDecimal delivered = BigDecimal.ZERO;
            for (SoDoUsageLine usage : usagesBySoLine.getOrDefault(line.soTransactionId(), List.of())) {
                BigDecimal soQty = nvl(usage.soQuantity());
                ordered = ordered.add(soQty);
                delivered = delivered.add(soQty.multiply(issuedRatio(usage, issuedByDoLine)));
            }
            BigDecimal open = quantity.subtract(delivered).max(BigDecimal.ZERO);
            if (open.signum() <= 0) {
                continue;
            }
            ItemDTO item = itemById.get(line.itemId());
            result.add(SoOpenDemandDTO.builder()
                    .soTransactionId(line.soTransactionId())
                    .soHeaderId(line.soHeaderId())
                    .soHeaderCode(line.soHeaderCode())
                    .itemId(line.itemId())
                    .itemCode(item == null ? null : item.getCode())
                    .itemName(line.itemName() != null ? line.itemName() : item == null ? null : item.getName())
                    .siteId(line.siteId())
                    .warehouseId(line.warehouseId())
                    .unit(line.unit())
                    .deliveryDate(deliveryDate(line))
                    .quantity(quantity)
                    .deliveryOrderedQty(ordered)
                    .deliveredQty(delivered)
                    .openQty(open)
                    .build());
        }
        result.sort(Comparator.comparing(SoOpenDemandDTO::getDeliveryDate, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(SoOpenDemandDTO::getSoHeaderCode, Comparator.nullsLast(Comparator.naturalOrder())));
        return result;
    }

    /** Ngày giao của dòng: ngày giao đầu dòng → ngày giao cuối dòng → ngày giao SO → ngày chứng từ. */
    static Instant deliveryDate(SoOpenLine line) {
        if (line.firstDeliveryDate() != null) {
            return line.firstDeliveryDate();
        }
        if (line.lastDeliveryDate() != null) {
            return line.lastDeliveryDate();
        }
        return line.shippingDate() != null ? line.shippingDate() : line.documentDate();
    }

    /** Tỷ lệ đã xuất kho của dòng DO, chặn trong [0, 1]; dòng DO không có SL thì coi như chưa xuất. */
    private static BigDecimal issuedRatio(SoDoUsageLine usage, Map<Long, BigDecimal> issuedByDoLine) {
        BigDecimal doQty = nvl(usage.doLineQuantity());
        if (doQty.signum() <= 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal issued = issuedByDoLine.getOrDefault(usage.doTransactionId(), BigDecimal.ZERO);
        BigDecimal ratio = issued.divide(doQty, 10, RoundingMode.HALF_UP);
        return ratio.min(BigDecimal.ONE).max(BigDecimal.ZERO);
    }

    private Map<Long, BigDecimal> issuedByDoLine(Long cid, List<SoDoUsageLine> usages) {
        if (usages.isEmpty()) {
            return Map.of();
        }
        Set<String> doCodes = usages.stream().map(SoDoUsageLine::doHeaderCode).filter(Objects::nonNull).collect(Collectors.toSet());
        if (doCodes.isEmpty()) {
            return Map.of();
        }
        Map<Long, BigDecimal> result = new HashMap<>();
        chunks(usages.stream().map(SoDoUsageLine::doTransactionId).filter(Objects::nonNull).distinct().toList())
                .forEach(ids -> {
                    try (Stream<InventoryUsageSummary> stream = refUsageRepo.sumDoGiUsage(cid, ids, doCodes)) {
                        stream.forEach(s -> result.merge(s.sourceTransId(), nvl(s.quantity()), BigDecimal::add));
                    }
                });
        return result;
    }

    private static Stream<Set<Long>> chunks(List<Long> ids) {
        List<Set<Long>> result = new ArrayList<>();
        for (int i = 0; i < ids.size(); i += CHUNK) {
            result.add(new HashSet<>(ids.subList(i, Math.min(ids.size(), i + CHUNK))));
        }
        return result.stream();
    }

    private static BigDecimal nvl(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
