package com.xdp.condition.sdk.utils;

import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;

public class DateUtils extends com.xdp.md.sdk.utils.DateUtils {

    protected static final ZoneId DEFAULT_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    public static Instant toStartOfDay(Instant instant) {
        return instant.atZone(DEFAULT_ZONE)
                .toLocalDate()
                .atStartOfDay(DEFAULT_ZONE)
                .toInstant();
    }

    public static Instant toEndOfDay(Instant instant) {
        return instant.atZone(DEFAULT_ZONE)
                .toLocalDate()
                .atTime(LocalTime.MAX)
                .atZone(DEFAULT_ZONE)
                .toInstant();
    }

}
