package com.xdp.condition.sdk.utils;

import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;

/**
 * Tính period_code và effective dates từ effectiveType / periodType.
 * period_code format: MONTHLY_2026-06 | QUARTERLY_2026-Q2 | YEARLY_2026 | CUSTOM_20260610_20260620
 */
public class EffectiveDateHelper {

    public record DateRange(LocalDate from, LocalDate to) {}

    /**
     * @param effectiveType FIXED | PERIOD
     * @param periodType    MONTHLY | QUARTERLY | YEARLY | CUSTOM (null khi FIXED)
     * @param customFrom    chỉ dùng khi CUSTOM
     * @param customTo      chỉ dùng khi CUSTOM
     * @param ref           ngày tham chiếu (thường là ngày hiện tại hoặc approve_date)
     */
    public static String calcPeriodCode(String effectiveType, String periodType,
                                        LocalDate customFrom, LocalDate customTo,
                                        LocalDate ref) {
        if (!"PERIOD".equals(effectiveType)) return null;
        if (periodType == null) return null;

        return switch (periodType) {
            case "MONTHLY"   -> "MONTHLY_" + ref.getYear() + "-" + String.format("%02d", ref.getMonthValue());
            case "QUARTERLY" -> "QUARTERLY_" + ref.getYear() + "-Q" + ((ref.getMonthValue() - 1) / 3 + 1);
            case "YEARLY"    -> "YEARLY_" + ref.getYear();
            case "CUSTOM"    -> {
                if (customFrom == null || customTo == null) yield null;
                yield "CUSTOM_"
                        + customFrom.toString().replace("-", "")
                        + "_"
                        + customTo.toString().replace("-", "");
            }
            default -> null;
        };
    }

    /**
     * Trả về (effectiveFrom, effectiveTo) tương ứng với kỳ hiệu lực.
     * FIXED → (ref, null); kỳ có kỳ hạn → ngày đầu/cuối kỳ.
     */
    public static DateRange calcEffectiveDates(String effectiveType, String periodType,
                                               LocalDate customFrom, LocalDate customTo,
                                               LocalDate ref) {
        if (!"PERIOD".equals(effectiveType)) {
            return new DateRange(ref, null);  // FIXED: từ approve_date → vô hạn
        }
        if (periodType == null) return new DateRange(ref, null);

        return switch (periodType) {
            case "MONTHLY" -> {
                YearMonth ym = YearMonth.of(ref.getYear(), ref.getMonthValue());
                yield new DateRange(ym.atDay(1), ym.atEndOfMonth());
            }
            case "QUARTERLY" -> {
                int quarter = (ref.getMonthValue() - 1) / 3;
                int startMonth = quarter * 3 + 1;
                YearMonth start = YearMonth.of(ref.getYear(), startMonth);
                YearMonth end   = start.plusMonths(2);
                yield new DateRange(start.atDay(1), end.atEndOfMonth());
            }
            case "YEARLY" -> new DateRange(
                    LocalDate.of(ref.getYear(), 1, 1),
                    LocalDate.of(ref.getYear(), 12, 31)
            );
            case "CUSTOM" -> {
                if (customFrom == null || customTo == null) yield new DateRange(ref, null);
                yield new DateRange(customFrom, customTo);
            }
            default -> new DateRange(ref, null);
        };
    }

    /** Chuyển Instant → LocalDate theo timezone Asia/Ho_Chi_Minh. Null-safe. */
    public static LocalDate toLocalDate(Instant instant) {
        if (instant == null) return null;
        return instant.atZone(ZoneId.of("Asia/Ho_Chi_Minh")).toLocalDate();
    }

    private EffectiveDateHelper() {}
}
