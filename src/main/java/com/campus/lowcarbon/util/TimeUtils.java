package com.campus.lowcarbon.util;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 时间工具类。
 */
public final class TimeUtils {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    private TimeUtils() {
    }

    public static String now() {
        return LocalDateTime.now().format(FORMATTER);
    }
}
