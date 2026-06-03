package com.xdp.condition.sdk.utils;

import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

public class DateUtils extends com.xdp.md.sdk.utils.DateUtils {

    protected static final ZoneId DEFAULT_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    public static Instant normalizeFromDate(Instant instant) {
        if (instant == null) return null;

        ZonedDateTime zdt = instant.atZone(DEFAULT_ZONE);
        LocalTime time = zdt.toLocalTime();

        if (time.equals(LocalTime.MIDNIGHT)) {
            return zdt.toLocalDate()
                    .atStartOfDay(DEFAULT_ZONE)
                    .toInstant();
        }

        return instant;
    }

    public static Instant normalizeToDate(Instant instant) {
        if (instant == null) return null;

        ZonedDateTime zdt = instant.atZone(DEFAULT_ZONE);
        LocalTime time = zdt.toLocalTime();

        if (time.equals(LocalTime.MIDNIGHT)) {
            return zdt.toLocalDate()
                    .atTime(LocalTime.of(23, 59, 59))
                    .atZone(DEFAULT_ZONE)
                    .toInstant();
        }

        return instant;
    }

}
