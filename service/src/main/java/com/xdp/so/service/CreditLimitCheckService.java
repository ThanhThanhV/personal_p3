package com.xdp.so.service;

import com.xdp.lib.dto.RequestContext;
import com.xdp.so.dto.crm.CreditUsageDTO;
import com.xdp.so.dto.response.CreditCheckResult;
import com.xdp.so.intergration.CrmCreditClient;
import com.xdp.so.intergration.MdmExchangeRateClient;
import com.xdp.so.repository.SoHeaderRepo;
import com.xdp.so.utils.ApplicationConstants;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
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
    private final SoHeaderRepo soHeaderRepo;


    public CreditCheckResult check(RequestContext ctx, Long customerId, String customerCode,
                                   BigDecimal soTotalAfterTax, String soCurrency) {
        return check(ctx, customerId, customerCode, soTotalAfterTax, soCurrency, null);
    }

    /**
     * @param customerCode Mã KH — dùng để tính tổng SO pending (OD-003) qua
     *                      sumPendingTotalByCustomer()
     */
    public CreditCheckResult check(RequestContext ctx, Long customerId, String customerCode,
                                   BigDecimal soTotalAfterTax, String soCurrency, Long excludeId) {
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
            // checkCreditLimit=null: KH không tồn tại trong CRM hoặc chưa cấu hình hạn mức
            // (CRM không trả 404 cho account không tồn tại, chỉ trả 200 + object rỗng).
            log.info("[FR-013] customerId={}, customerCode={} không bật check hạn mức tín dụng (checkCreditLimit={}), skip check",
                    customerId, customerCode, credit.getCheckCreditLimit());
            return CreditCheckResult.pass();
        }

        BigDecimal remaining = credit.getRemainingCredit();
        String creditCurrency = credit.getCurrencyCode();

        if (remaining == null) {
            log.info("[FR-013] remainingCredit is null for customerId={}, skip check", customerId);
            return CreditCheckResult.pass();
        }

        // Bước 2: quy đổi tỷ giá
        BigDecimal exchangeRate;
        if (soCurrency != null && soCurrency.equalsIgnoreCase(creditCurrency)) {
            exchangeRate = BigDecimal.ONE;
        } else {
            Optional<BigDecimal> rateOpt = mdmExchangeRateClient.getExchangeRate(ctx, soCurrency, creditCurrency);
            if (rateOpt.isEmpty()) {
                // Chưa quy đổi được nên không có convertedValue; vẫn trả remaining + currency để FE hiển thị
                return CreditCheckResult.block(null, remaining, creditCurrency,
                        "Không tìm thấy tỷ giá quy đổi để kiểm tra hạn mức (" + soCurrency + " → " + creditCurrency + ")");
            }
            exchangeRate = rateOpt.get();
        }

        // CRM chỉ tính SO approved vào usedCredit → cộng thêm SO pending
        // của cùng KH (chưa được CRM trừ) để ra hạn mức thực còn lại.
        // chỉ tính SO pending cùng currency với creditCurrency,
        // nên pendingTotal đã ở đúng đơn vị của remaining — không cần quy đổi lại tỷ giá.
        BigDecimal pendingTotal = soHeaderRepo.sumPendingTotalByCustomer(
                ctx.getCompanyId(), customerCode, ApplicationConstants.STATUS_PENDING, creditCurrency, excludeId);
        BigDecimal effectiveRemaining = remaining.subtract(pendingTotal);

        // tính + so sánh
        BigDecimal total = soTotalAfterTax != null ? soTotalAfterTax : BigDecimal.ZERO;
        BigDecimal convertedValue = total.multiply(exchangeRate);

        if (convertedValue.compareTo(effectiveRemaining) <= 0) {
            return CreditCheckResult.pass();
        }

        String policy = credit.getCreditOverPolicy();
        log.info("[FR-013] Credit exceeded: customerId={}, converted={}, remaining={}, pendingTotal={}, effectiveRemaining={}, policy={}",
                customerId, convertedValue, remaining, pendingTotal, effectiveRemaining, policy);

        if ("WARNING".equalsIgnoreCase(policy)) {
            return CreditCheckResult.warning(convertedValue, effectiveRemaining, creditCurrency);
        }
        // BLOCK hoặc policy không xác định → luôn block
        return CreditCheckResult.block(convertedValue, effectiveRemaining, creditCurrency,
                "Đơn hàng vượt quá hạn mức tín dụng của KH");
    }
}
