package com.example.finalexam2026.util;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

/** Small helpers for formatting and calculating borrowing dates. */
public final class DateUtils {
    private DateUtils() {
    }

    public static String format(Date date) {
        if (date == null) return "-";
        return new SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(date);
    }

    /** Chat time: "15:42" for today, "20 Dec, 15:42" for older messages. */
    public static String formatChatTime(Date date) {
        if (date == null) return "";
        Calendar then = Calendar.getInstance();
        then.setTime(date);
        Calendar now = Calendar.getInstance();
        boolean today = then.get(Calendar.YEAR) == now.get(Calendar.YEAR)
                && then.get(Calendar.DAY_OF_YEAR) == now.get(Calendar.DAY_OF_YEAR);
        return new SimpleDateFormat(today ? "HH:mm" : "dd MMM, HH:mm", Locale.getDefault()).format(date);
    }

    public static Date addDays(Date date, int days) {
        Calendar cal = Calendar.getInstance();
        cal.setTime(date);
        cal.add(Calendar.DAY_OF_YEAR, days);
        return cal.getTime();
    }

    /** Whole days that 'due' lies in the past (0 if not overdue). */
    public static long daysOverdue(Date due) {
        if (due == null) return 0;
        long diff = System.currentTimeMillis() - due.getTime();
        return diff > 0 ? TimeUnit.MILLISECONDS.toDays(diff) : 0;
    }
}
