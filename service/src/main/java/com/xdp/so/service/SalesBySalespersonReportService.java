package com.xdp.so.service;

import com.xdp.lib.dto.RequestContext;
import com.xdp.so.dto.response.SalesBySalespersonReportRow;
import com.xdp.so.dto.search.SalesBySalespersonReportSearch;
import com.xdp.so.repository.SoTransactionRepo;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Báo cáo doanh số theo người bán hàng: SO đã duyệt trong khoảng thời gian,
 * nhóm theo Nhân viên bán hàng > Mã hàng > Loại tiền, cộng dồn Số lượng và Doanh số.
 */
@Service
@RequiredArgsConstructor
@FieldDefaults(level = lombok.AccessLevel.PRIVATE)
public class SalesBySalespersonReportService {

    final SoTransactionRepo soTransactionRepo;

    @Transactional(readOnly = true)
    public List<SalesBySalespersonReportRow> report(RequestContext context, SalesBySalespersonReportSearch search) {
        return soTransactionRepo.salesBySalespersonReport(
                context.getCompanyId(),
                search.getFromDate(),
                search.getToDate(),
                search.requestersOrDefault(),
                search.currenciesOrDefault()
        );
    }
}
