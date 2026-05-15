/*
package com.xdp.so.service;

import com.xdp.so.model.SaleOrder;
import com.xdp.so.model.SaleOrderHeader;
import com.xdp.so.repository.SaleOrderHeaderRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Instant;
import java.util.List;
import java.util.Map;

@Service
public class SaleOrderHeaderService {

    @Autowired
    private SaleOrderHeaderRepo repo;

    public void saveHeader(SaleOrder saleOrder) {
        Map<String, Object> data = saleOrder.getData();
        if (data == null) return;
        List<SaleOrderHeader> headers = fromMap(saleOrder.getCompanyId(), saleOrder.getId(), data);
        repo.deleteBySaleOrderId(saleOrder.getCompanyId(),saleOrder.getId());
        repo.saveAll(headers);
    }

    public static List<SaleOrderHeader> fromMap(Long companyId, Long saleOrderId, Map<String, Object> headerMap) {
        List<SaleOrderHeader> headers = new ArrayList<>();
        for (Map.Entry<String, Object> entry : headerMap.entrySet()) {
            String headerCode = entry.getKey();
            Object value = entry.getValue();

            SaleOrderHeader header = createHeaderFromValue(companyId, saleOrderId, headerCode, value);
            if (header != null) {
                headers.add(header);
            }
        }

        return headers;
    }

    private static SaleOrderHeader createHeaderFromValue(Long companyId, Long saleOrderId, String headerCode, Object value) {
        if (value == null) {
            return null;
        }
        // Check instance để xác định kiểu dữ liệu
        if (value instanceof Instant) {
            return SaleOrderHeader.of(companyId, saleOrderId, headerCode, (Instant) value);
        } else if (value instanceof LocalDateTime) {
            Instant date = Instant.from(((LocalDateTime) value).atZone(ZoneId.of("Asia/Ho_Chi_Minh")).toInstant());
            return SaleOrderHeader.of(companyId, saleOrderId, headerCode, date);
        } else if (value instanceof BigDecimal) {
            return SaleOrderHeader.of(companyId, saleOrderId, headerCode, (BigDecimal) value);
        } else if (value instanceof Integer || value instanceof Long || value instanceof Double || value instanceof Float) {
            BigDecimal numberValue = new BigDecimal(value.toString());
            return SaleOrderHeader.of(companyId, saleOrderId, headerCode, numberValue);
        } else if (value instanceof String) {
            return SaleOrderHeader.of(companyId, saleOrderId, headerCode, (String) value);
        } else {
            // Fallback: convert sang String
            return SaleOrderHeader.of(companyId, saleOrderId, headerCode, value.toString());
        }
    }
}
*/
