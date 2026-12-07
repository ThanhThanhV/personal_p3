package com.xdp.so.migrate.service.refusage;

import com.xdp.so.migrate.constant.MigrationConstants.IssueCode;
import com.xdp.so.migrate.constant.MigrationConstants.Message;
import com.xdp.so.migrate.constant.MigrationConstants.RefUsage;
import com.xdp.so.migrate.dto.refusage.RefUsageMigrationIssue;
import com.xdp.so.migrate.dto.refusage.RefUsageMigrationRow;
import com.xdp.so.migrate.service.refusage.RefUsageMigrationRepository.QuantityStorage;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Lập lại ledger thuần từ chứng từ gốc; không gọi query/API/save hoặc đọc ledger sai để tính delta.
 * SO–DO giữ lượng từ khi DO pending; DO–GI chỉ phản ánh GI đã ghi sổ còn hiệu lực.
 * So cặp bằng mã master liên service. Không áp cấu hình/active hiện tại lên chứng từ lịch sử hợp lệ.
 */
@Component
public class RefUsageMigrationPlanner {

    public record Plan(List<RefUsageMigrationRow> rows, int errorCount, List<RefUsageMigrationIssue> errors) {
    }

    private record SourceKey(String type, Long id) {
    }

    /**
     * Nạp map nguồn một lần, dựng riêng hai cạnh SO→DO và DO→GI rồi cộng đủ mọi đích của từng dòng nguồn.
     * Dòng sai vẫn được thu lỗi để người vận hành sửa một lượt; plan có lỗi không bao giờ được ghi một phần.
     */
    public Plan prepare(List<MigrationDocument> orders, List<MigrationDocument> deliveries,
                        List<MigrationDocument> issues, Map<String, MigrationItem> items,
                        List<QuantityStorage> storage, int detailLimit) {
        Map<Long, MigrationDocument> soById = orders.stream()
                .collect(Collectors.toMap(MigrationDocument::id, Function.identity()));
        Map<Long, MigrationDocument> doById = deliveries.stream()
                .collect(Collectors.toMap(MigrationDocument::id, Function.identity()));
        Problems problems = new Problems(detailLimit);
        List<RefUsageMigrationRow> rows = new ArrayList<>();
        MigrationUnitConverter rates = new MigrationUnitConverter();
        Map<SourceKey, BigDecimal> used = new LinkedHashMap<>();
        Map<SourceKey, MigrationDocument> sources = new HashMap<>();
        Map<SourceKey, List<String>> targets = new HashMap<>();

        // Hai vòng hiện hữu tương ứng hai loại ledger; mọi dữ liệu đã nằm trong snapshot trước khi chạy.
        for (MigrationDocument delivery : deliveries) {
            if (!active(delivery) || !Objects.equals(delivery.headerStatus(), RefUsage.APPROVED)
                    && !Objects.equals(delivery.headerStatus(), RefUsage.PENDING)) {
                continue;
            }
            if (delivery.refId() == null && !StringUtils.hasText(delivery.refCode())
                    && !StringUtils.hasText(delivery.refHeaderCode())) {
                continue; // DO độc lập không phát sinh SO–DO, nhưng vẫn có thể là nguồn của GI.
            }
            append(delivery, soById.get(delivery.refId()), items, rates, storage,
                    rows, used, sources, targets, problems);
        }
        for (MigrationDocument issue : issues) {
            if (!issue.posted()) {
                problems.add(IssueCode.ISSUE_NOT_POSTED, issue, null, issue.quantity(), issue.unit(),
                        describe(Message.ISSUE_NOT_POSTED, issue, issue.refHeaderCode()));
                continue;
            }
            append(issue, doById.get(issue.refId()), items, rates, storage, rows, used, sources, targets, problems);
        }

        // Cộng mọi đích chung nguồn trước khi kiểm vượt. Không làm tròn hoặc cắt lượng dư về 0.
        for (Map.Entry<SourceKey, BigDecimal> entry : used.entrySet()) {
            MigrationDocument source = sources.get(entry.getKey());
            MigrationItem item = items.get(source.itemCode());
            BigDecimal limit = source.quantity().multiply(rates.rate(item, source.unit()));
            if (entry.getValue().compareTo(limit) > 0) {
                problems.add(IssueCode.SOURCE_EXCEEDED, source, limit, entry.getValue(), item.unit(),
                        Message.SOURCE_EXCEEDED.text(source.type(), label(source.headerCode()),
                                label(source.code()), label(source.itemCode()), label(source.itemName()),
                                limit.toPlainString(), entry.getValue().toPlainString(), item.unit(),
                                String.join("; ", targets.get(entry.getKey()))));
            }
        }
        return new Plan(List.copyOf(rows), problems.count, List.copyOf(problems.details));
    }

    /**
     * Mỗi cặp đi theo thứ tự nguồn/trạng thái → master/phạm vi → quy đổi → precision → gom lượng theo nguồn.
     * Chỉ thêm row khi cặp hợp lệ; gom lỗi để báo đủ cho người vận hành, không ghi một phần những row đã tính.
     * Hàm này chỉ dùng snapshot trong bộ nhớ; không gọi repository, API hoặc tự sửa master/tham chiếu.
     */
    private void append(MigrationDocument target, MigrationDocument source, Map<String, MigrationItem> items,
                        MigrationUnitConverter rates, List<QuantityStorage> storage,
                        List<RefUsageMigrationRow> rows, Map<SourceKey, BigDecimal> used,
                        Map<SourceKey, MigrationDocument> sources, Map<SourceKey, List<String>> targets,
                        Problems problems) {
        if (source == null || !active(source) || !Objects.equals(source.headerStatus(), RefUsage.APPROVED)
                || !validHeader(source) || !validHeader(target)
                || !Objects.equals(target.refHeaderCode(), source.headerCode())
                || StringUtils.hasText(target.refCode()) && !Objects.equals(target.refCode(), source.code())) {
            problems.add(IssueCode.SOURCE_INVALID, target, null, null, target.unit(),
                    describe(Message.SOURCE_INVALID, target, source == null ? "—" : source.headerCode()));
            return;
        }
        if (!hasMasterCodes(source) || !hasMasterCodes(target)) {
            problems.add(IssueCode.MASTER_MISSING, target, null, null, target.unit(),
                    describe(Message.MASTER_MISSING, target, source.headerCode() + " / " + label(source.itemCode())
                            + " / " + label(source.siteCode()) + " / " + label(source.warehouseCode())));
            return;
        }
        if (!Objects.equals(source.itemCode(), target.itemCode())
                || !Objects.equals(source.siteCode(), target.siteCode())
                || !Objects.equals(source.warehouseCode(), target.warehouseCode())
                || !Objects.equals(source.locationId(), target.locationId())) {
            problems.add(IssueCode.DIMENSION_MISMATCH, target, null, null, target.unit(),
                    describe(Message.DIMENSION_MISMATCH, target, source.headerCode() + " / " + source.itemCode()
                            + " / " + source.siteCode() + " / " + source.warehouseCode()
                            + " / location=" + source.locationId()));
            return;
        }
        MigrationItem item = items.get(target.itemCode());
        if (item == null || !StringUtils.hasText(item.unit())
                || !positive(source.quantity()) || !positive(target.quantity())) {
            problems.add(IssueCode.QUANTITY_INVALID, target, source.quantity(), target.quantity(), target.unit(),
                    describe(Message.QUANTITY_INVALID, target, source.headerCode()));
            return;
        }

        BigDecimal base;
        BigDecimal sourceQuantity;
        try {
            rates.validateQuantity(item, source.unit(), source.quantity());
            rates.validateQuantity(item, target.unit(), target.quantity());
            BigDecimal sourceRate = rates.rate(item, source.unit());
            base = target.quantity().multiply(rates.rate(item, target.unit()));
            // Chỉ chia chính xác: lượng nguồn là quantity dùng trực tiếp bởi search-for-ref.
            sourceQuantity = base.divide(sourceRate);
        } catch (IllegalArgumentException | ArithmeticException exception) {
            problems.add(IssueCode.CONVERSION_INVALID, target, source.quantity(), target.quantity(), target.unit(),
                    Message.CONVERSION_INVALID.text(target.type(), label(target.headerCode()),
                            label(target.code()), label(target.itemCode()), label(target.itemName()),
                            target.unit(), source.unit(), item.unit(), source.headerCode()));
            return;
        }
        if (storage.size() != 2 || storage.stream().anyMatch(column -> !column.accepts(
                "quantity".equals(column.column()) ? sourceQuantity : base))) {
            problems.add(IssueCode.CONVERSION_PRECISION, target, sourceQuantity, base, item.unit(),
                    Message.CONVERSION_PRECISION.text(target.type(), label(target.headerCode()),
                            label(target.code()), label(target.itemCode()), label(target.itemName()),
                            sourceQuantity.toPlainString(), source.unit(), base.toPlainString(), item.unit()));
            return;
        }

        SourceKey key = new SourceKey(source.type(), source.id());
        sources.putIfAbsent(key, source);
        used.merge(key, base, BigDecimal::add);
        // Tối đa 20 đích trong một thông báo; tổng lượng vẫn tính đủ, không tăng kích thước response vô hạn.
        List<String> related = targets.computeIfAbsent(key, ignored -> new ArrayList<>());
        if (related.size() < RefUsage.RELATED_TARGET_LIMIT) {
            related.add(target.type() + " " + target.headerCode() + " / " + target.code() + ": "
                    + target.quantity().toPlainString() + " " + target.unit());
        }
        rows.add(new RefUsageMigrationRow(source.type(), source.headerCode(), source.id(), target.type(),
                target.headerCode(), target.id(), item.code(), item.name(), sourceQuantity, source.unit(),
                base, item.unit()));
    }

    private static boolean validHeader(MigrationDocument row) {
        return StringUtils.hasText(row.headerCode()) && StringUtils.hasText(row.code())
                && Objects.equals(row.headerCode(), row.storedHeaderCode());
    }

    private static boolean hasMasterCodes(MigrationDocument row) {
        return StringUtils.hasText(row.itemCode()) && StringUtils.hasText(row.siteCode())
                && StringUtils.hasText(row.warehouseCode());
    }

    private static boolean active(MigrationDocument row) {
        return Objects.equals(row.lineStatus(), RefUsage.ENTITY_ACTIVE);
    }

    private static boolean positive(BigDecimal quantity) {
        return quantity != null && quantity.signum() > 0;
    }

    private static String describe(Message message, MigrationDocument row, String source) {
        return message.text(row.type(), label(row.headerCode()), label(row.code()),
                label(row.itemCode()), label(row.itemName()), label(row.siteCode()), label(row.warehouseCode()),
                label(source), label(row.refHeaderCode()));
    }

    private static String label(String value) {
        return StringUtils.hasText(value) ? value : "—";
    }

    private static final class Problems {

        private final int limit;
        private final List<RefUsageMigrationIssue> details = new ArrayList<>();
        private int count;

        private Problems(int limit) {
            this.limit = limit;
        }

        private void add(IssueCode code, MigrationDocument row, BigDecimal source, BigDecimal used,
                         String unit, String message) {
            count++;
            if (details.size() < limit) {
                details.add(new RefUsageMigrationIssue(code.name(), row.type(), row.headerCode(), row.code(),
                        row.refHeaderCode(), row.itemCode(), row.itemName(), row.siteCode(), row.warehouseCode(),
                        source, used, unit, message));
            }
        }
    }
}
