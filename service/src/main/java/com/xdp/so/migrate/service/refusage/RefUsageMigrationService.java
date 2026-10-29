package com.xdp.so.migrate.service.refusage;

import com.xdp.lib.dto.RequestContext;
import com.xdp.so.migrate.constant.MigrationConstants.RefUsage;
import com.xdp.so.migrate.constant.MigrationConstants.ResultState;
import com.xdp.so.migrate.constant.MigrationConstants.Validation;
import com.xdp.so.migrate.dto.refusage.RefUsageMigrationRequest;
import com.xdp.so.migrate.dto.refusage.RefUsageMigrationResult;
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

    /**
     * Đọc luồng theo ba pha: (1) khóa nếu sync và chụp chứng từ có giới hạn; (2) planner chỉ tính/thu lỗi;
     * (3) chỉ replace khi toàn company không có lỗi. Không dùng preview/check trước đó làm lệnh ghi.
     * Check không ghi dữ liệu; sync có lỗi trả BLOCKED và giữ nguyên toàn bộ ledger cũ.
     */
    @Transactional(isolation = Isolation.REPEATABLE_READ, timeout = 120, rollbackFor = Exception.class)
    public RefUsageMigrationResult run(RequestContext context, RefUsageMigrationRequest request) {
        validate(context, request);

        // Pha 1: xác định chế độ và giữ khóa trước snapshot; check không khóa bảng/ghi dữ liệu.
        boolean checkOnly = request.checkOnly();
        if (!checkOnly) {
            repository.lockForSync();
        }

        // Mỗi query đọc tối đa phần hạn mức còn lại + 1 để phát hiện vượt, không tải vô hạn rồi cắt ở Java.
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

        // Pha 2: nạp Item/quy đổi một batch rồi chuyển cho planner thuần; không truy vấn trong vòng tính.
        Set<String> itemCodes = new HashSet<>();
        Stream.of(orders, deliveries, issues).flatMap(List::stream).map(MigrationDocument::itemCode)
                .filter(StringUtils::hasText).forEach(itemCodes::add);
        Map<String, MigrationItem> items = repository.readItems(context.getCompanyId(), itemCodes);
        long existing = repository.countExisting(context.getCompanyId());
        RefUsageMigrationPlanner.Plan plan = planner.prepare(orders, deliveries, issues, items,
                repository.readQuantityStorage(), request.resultLimit());

        // Pha 3: chỉ thay ledger khi cả company sạch lỗi; exception khi ghi rollback cả DELETE và INSERT.
        int deleted = 0;
        int inserted = 0;
        ResultState state = plan.errorCount() > 0 ? ResultState.BLOCKED : ResultState.CHECKED;
        if (!checkOnly && plan.errorCount() == 0) {
            deleted = repository.replace(context, plan.rows());
            inserted = plan.rows().size();
            state = ResultState.SYNCED;
        }
        return new RefUsageMigrationResult(context.getCompanyId(), checkOnly, state.name(), scanned, existing,
                plan.rows().size(), deleted, inserted, plan.errorCount(), plan.errorCount() > plan.errors().size(),
                plan.errors(), plan.rows().stream().limit(request.resultLimit()).toList());
    }

    private void validate(RequestContext context, RefUsageMigrationRequest request) {
        if (context == null || context.getCompanyId() == null || context.getCompanyId() <= 0 || request == null
                || request.checkOnly() == null || request.rowLimit() < 1 || request.rowLimit() > RefUsage.MAX_ROWS
                || request.resultLimit() < 1 || request.resultLimit() > RefUsage.MAX_DETAIL_LIMIT) {
            throw Validation.REQUEST_INVALID.exception();
        }
    }

    private void checkLimit(int scanned, int limit) {
        if (scanned > limit) {
            throw Validation.LIMIT_EXCEEDED.exception(limit);
        }
    }
}
