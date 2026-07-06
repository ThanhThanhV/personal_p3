package com.xdp.so.service;

import com.xdp.lib.dto.RequestContext;
import com.xdp.so.dto.crm.CreditUsageDTO;
import com.xdp.so.dto.response.CreditCheckResult;
import com.xdp.so.intergration.CrmCreditClient;
import com.xdp.so.intergration.MdmExchangeRateClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;

/**
 * Business engine kiểm tra hạn mức tín dụng KH khi Lưu SO (FR-013).
 *
 * Flow 3 bước:
 *  1. Gọi CRM lấy credit info; nếu checkCreditLimit=false → PASS ngay
 *  2. Quy đổi soTotalAfterTax về tiền tệ hạn mức qua MDM tỷ giá
 *  3. So sánh convertedValue vs remainingCredit → PASS / WARNING / BLOCK
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class CreditLimitCheckService {

    private final CrmCreditClient crmCreditClient;
    private final MdmExchangeRateClient mdmExchangeRateClient;

    public CreditCheckResult check(RequestContext ctx, Long customerId,
                                   BigDecimal soTotalAfterTax, String soCurrency) {
        if (customerId == null) {
            return CreditCheckResult.pass();
        }

        // Bước 1: lấy credit info từ CRM
        Optional<CreditUsageDTO> creditOpt = crmCreditClient.getCreditUsage(ctx, customerId);
        if (creditOpt.isEmpty()) {
            log.info("[FR-013] CRM returned no credit data for customerId={}, skip check", customerId);
            return CreditCheckResult.pass();
        }

        CreditUsageDTO credit = creditOpt.get();
        if (!Boolean.TRUE.equals(credit.getCheckCreditLimit())) {
            return CreditCheckResult.pass();
        }

        BigDecimal remaining = credit.getRemainingCredit();
        String creditCurrency = credit.getCurrencyCode();
        // TODO OD-003: CRM tính remainingCredit có exclude SO đang pending/chưa approve không?
        // Nếu CRM include SO pending → có thể block oan. Cần confirm với CRM team / Finance.

        if (remaining == null) {
            log.info("[FR-013] remainingCredit is null for customerId={}, skip check", customerId);
            return CreditCheckResult.pass();
        }

        // Bước 2: quy đổi tỷ giá
        BigDecimal exchangeRate;
        if (soCurrency != null && soCurrency.equalsIgnoreCase(creditCurrency)) {
            exchangeRate = BigDecimal.ONE;
        } else {
            Optional<BigDecimal> rateOpt = mdmExchangeRateClient.getExchangeRate(soCurrency, creditCurrency);
            if (rateOpt.isEmpty()) {
                return CreditCheckResult.blockReason(
                        "Không tìm thấy tỷ giá quy đổi để kiểm tra hạn mức (" + soCurrency + " → " + creditCurrency + ")");
            }
            exchangeRate = rateOpt.get();
        }

        // Bước 3: tính + so sánh
        BigDecimal total = soTotalAfterTax != null ? soTotalAfterTax : BigDecimal.ZERO;
        BigDecimal convertedValue = total.multiply(exchangeRate).setScale(2, RoundingMode.HALF_UP);

        if (convertedValue.compareTo(remaining) <= 0) {
            return CreditCheckResult.pass();
        }

        String policy = credit.getCreditOverPolicy();
        log.info("[FR-013] Credit exceeded: customerId={}, converted={}, remaining={}, policy={}",
                customerId, convertedValue, remaining, policy);

        if ("WARNING".equalsIgnoreCase(policy)) {
            return CreditCheckResult.warning(convertedValue, remaining, creditCurrency);
        }
        // BLOCK hoặc policy không xác định → luôn block
        return CreditCheckResult.block(convertedValue, remaining, creditCurrency,
                "Đơn hàng vượt quá hạn mức tín dụng của KH");
    }
}
