package com.pos.util;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class DateUtils {

    private static final DateTimeFormatter ISO_SECONDS = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");
    private static final DateTimeFormatter RECEIPT_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter FILE_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter TIME_ONLY = DateTimeFormatter.ofPattern("HH:mm");

    public static String nowIso() {
        return LocalDateTime.now().format(ISO_SECONDS);
    }

    public static String nowReceipt() {
        return LocalDateTime.now().format(RECEIPT_FORMAT);
    }

    public static String todayFile() {
        return LocalDateTime.now().format(FILE_DATE_FORMAT);
    }

    public static String nowTime() {
        return LocalDateTime.now().format(TIME_ONLY);
    }

    public static String formatReceipt(LocalDateTime dt) {
        return dt.format(RECEIPT_FORMAT);
    }
}
