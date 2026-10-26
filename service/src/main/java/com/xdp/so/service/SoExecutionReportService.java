package com.xdp.so.service;

import com.xdp.lib.dto.RequestContext;
import com.xdp.so.dto.response.SoExecutionReportRow;
import com.xdp.so.dto.search.SoExecutionReportSearch;
import com.xdp.so.repository.SoTransactionRepo;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

import static com.xdp.so.dto.search.SoExecutionReportSearch.*;

/**
 * Báo cáo thực hiện đơn bán hàng (tương tự Báo cáo thực hiện đơn mua hàng bên scm-po-service):
 * <ul>
 *   <li>1 dòng / 1 dòng hàng SO. 1 SO tách nhiều DO → gộp 1 dòng, DO nằm trong {@code doRefs}.</li>
 *   <li>Số lượng xuất kho = tổng SL các DO đã duyệt (DO duyệt mới sync kho = hàng đã ra khỏi kho).</li>
 *   <li>Số lượng còn phải xuất = Số lượng bán − Số lượng xuất kho.</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
@FieldDefaults(level = lombok.AccessLevel.PRIVATE)
public class SoExecutionReportService {

    final SoTransactionRepo soTransactionRepo;

    @Transactional(readOnly = true)
    public List<SoExecutionReportRow> report(RequestContext context, SoExecutionReportSearch search) {
        Long cid = context.getCompanyId();
        List<SoExecutionReportRow> rows = soTransactionRepo.soExecutionReport(
                cid,
                search.getFromDate(),
                search.getToDate(),
                orDefaultLong(search.getWarehouseIds()),
                orDefaultString(search.getTypes()),
                orDefaultString(search.getCustomerCodes()),
                orDefaultString(search.getCurrencies()),
                orDefaultLong(search.getItemIds()),
                orDefaultString(search.getProgresses())
        );
        if (rows.isEmpty()) {
            return rows;
        }

        Set<Long> soTransactionIds = rows.stream()
                .map(SoExecutionReportRow::getSoTransactionId)
                .collect(Collectors.toSet());
        Map<Long, List<SoExecutionReportRow.DoRef>> doRefsBySoTransaction = new HashMap<>();
        for (Object[] r : soTransactionRepo.findDoRefsBySoTransactionIds(cid, soTransactionIds)) {
            doRefsBySoTransaction
                    .computeIfAbsent((Long) r[0], k -> new ArrayList<>())
                    .add(new SoExecutionReportRow.DoRef((Long) r[1], (String) r[2]));
        }

        rows.forEach(row -> {
            row.setDoRefs(doRefsBySoTransaction.getOrDefault(row.getSoTransactionId(), new ArrayList<>()));
            row.setProgress(progressOf(row));
        });
        return rows;
    }

    private static String progressOf(SoExecutionReportRow row) {
        BigDecimal issued = row.getIssuedQuantity();
        if (issued.signum() <= 0) {
            return PROGRESS_NOT_ISSUED;
        }
        return issued.compareTo(row.getQuantity()) >= 0 ? PROGRESS_COMPLETED : PROGRESS_PARTIAL;
    }
}
