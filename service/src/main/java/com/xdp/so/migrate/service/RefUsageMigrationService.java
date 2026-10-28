package com.xdp.so.migrate.service;

import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.so.migrate.dto.request.RefUsageMigrationRequest;
import com.xdp.so.migrate.dto.response.RefUsageMigrationResult;
import com.xdp.so.migrate.repository.MigrationDocument;
import com.xdp.so.migrate.repository.MigrationItem;
import com.xdp.so.migrate.repository.RefUsageMigrationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/** Điều phối độc lập với runtime. Khóa → snapshot → kiểm toàn bộ → replace batch cuối; lỗi rollback toàn company. */
@Service
@RequiredArgsConstructor
public class RefUsageMigrationService {
    private final RefUsageMigrationRepository repository;
    private final RefUsageMigrationPlanner planner;
    private final MigrationMessages messages;

    /**
     * Đọc luồng theo ba pha: (1) khóa nếu sync và chụp chứng từ có giới hạn; (2) planner chỉ tính/thu lỗi;
     * (3) chỉ replace khi toàn company không có lỗi. Không dùng preview/check trước đó làm lệnh ghi.
     * Check không ghi dữ liệu; sync có lỗi trả BLOCKED và giữ nguyên toàn bộ ledger cũ.
     */
    @Transactional(isolation = Isolation.REPEATABLE_READ, timeout = 120)
    public RefUsageMigrationResult run(RequestContext context, RefUsageMigrationRequest request) {
        validate(context, request);
        boolean checkOnly = request.checkOnly();
        if (!checkOnly) {
            repository.lockForSync();
        }

        int limit = request.rowLimit();
        List<MigrationDocument> orders = repository.readSalesDocuments(context.getCompanyId(), true, limit);
        checkLimit(orders.size(), limit);
        List<MigrationDocument> deliveries = repository.readSalesDocuments(
                context.getCompanyId(), false, limit - orders.size());
        checkLimit(orders.size() + deliveries.size(), limit);
        List<MigrationDocument> issues = repository.readIssues(
                context.getCompanyId(), limit - orders.size() - deliveries.size());
        int scanned = orders.size() + deliveries.size() + issues.size();
        checkLimit(scanned, limit);
        Set<String> itemCodes = new HashSet<>();
        Stream.of(orders, deliveries, issues).flatMap(List::stream).map(MigrationDocument::itemCode)
                .filter(StringUtils::hasText).forEach(itemCodes::add);
        Map<String, MigrationItem> items = repository.readItems(context.getCompanyId(), itemCodes);
        long existing = repository.countExisting(context.getCompanyId());
        RefUsageMigrationPlanner.Plan plan = planner.prepare(orders, deliveries, issues, items,
                repository.readQuantityStorage(), request.resultLimit());
        int deleted = 0;
        int inserted = 0;
        String state = plan.errorCount() > 0 ? "BLOCKED" : "CHECKED";
        if (!checkOnly && plan.errorCount() == 0) {
            deleted = repository.replace(context, plan.rows());
            inserted = plan.rows().size();
            state = "SYNCED";
        }
        return new RefUsageMigrationResult(context.getCompanyId(), checkOnly, state, scanned, existing,
                plan.rows().size(), deleted, inserted, plan.errorCount(), plan.errorCount() > plan.errors().size(),
                plan.errors(), plan.rows().stream().limit(request.resultLimit()).toList());
    }

    private void validate(RequestContext context, RefUsageMigrationRequest request) {
        if (context.getCompanyId() == null || context.getCompanyId() <= 0 || request == null
                || request.checkOnly() == null || request.rowLimit() < 1 || request.rowLimit() > 200000
                || request.resultLimit() < 1 || request.resultLimit() > 2000) {
            throw new BusinessException("9510", messages.text("request.invalid"));
        }
    }

    private void checkLimit(int scanned, int limit) {
        if (scanned > limit) {
            throw new BusinessException("9511", messages.text("limit.exceeded", limit));
        }
    }
}
