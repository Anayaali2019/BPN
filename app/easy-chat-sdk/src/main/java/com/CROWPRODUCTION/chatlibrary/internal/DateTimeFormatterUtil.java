package com.CROWPRODUCTION.chatlibrary.internal;

import androidx.annotation.NonNull;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/**
 * Formats timestamps, date separators, and last-seen labels cleanly.
 */
public final class DateTimeFormatterUtil {

    private DateTimeFormatterUtil() {
    }

    @NonNull
    public static String formatTime(long timestampMillis) {
        if (timestampMillis <= 0) return "";
        return new SimpleDateFormat("h:mm a", Locale.getDefault()).format(new Date(timestampMillis));
    }

    @NonNull
    public static String formatDateTime(long timestampMillis) {
        if (timestampMillis <= 0) return "";
        return new SimpleDateFormat("MMM d, yyyy 'at' h:mm a", Locale.getDefault())
                .format(new Date(timestampMillis));
    }

    @NonNull
    public static String formatDateSeparator(long timestampMillis) {
        if (timestampMillis <= 0) return "";
        Calendar target = Calendar.getInstance();
        target.setTimeInMillis(timestampMillis);

        Calendar today = Calendar.getInstance();
        if (isSameDay(target, today)) {
            return "Today";
        }
        Calendar yesterday = Calendar.getInstance();
        yesterday.add(Calendar.DAY_OF_YEAR, -1);
        if (isSameDay(target, yesterday)) {
            return "Yesterday";
        }
        return new SimpleDateFormat("MMMM d, yyyy", Locale.getDefault()).format(new Date(timestampMillis));
    }

    @NonNull
    public static String formatConversationListTime(long timestampMillis) {
        if (timestampMillis <= 0) return "";
        Calendar target = Calendar.getInstance();
        target.setTimeInMillis(timestampMillis);
        Calendar today = Calendar.getInstance();
        if (isSameDay(target, today)) {
            return formatTime(timestampMillis);
        }
        Calendar yesterday = Calendar.getInstance();
        yesterday.add(Calendar.DAY_OF_YEAR, -1);
        if (isSameDay(target, yesterday)) {
            return "Yesterday";
        }
        return new SimpleDateFormat("MM/dd/yy", Locale.getDefault()).format(new Date(timestampMillis));
    }

    @NonNull
    public static String formatLastSeen(long lastSeenMillis) {
        if (lastSeenMillis <= 0) return "offline";
        Calendar target = Calendar.getInstance();
        target.setTimeInMillis(lastSeenMillis);
        Calendar today = Calendar.getInstance();
        if (isSameDay(target, today)) {
            return "last seen today at " + formatTime(lastSeenMillis);
        }
        Calendar yesterday = Calendar.getInstance();
        yesterday.add(Calendar.DAY_OF_YEAR, -1);
        if (isSameDay(target, yesterday)) {
            return "last seen yesterday at " + formatTime(lastSeenMillis);
        }
        return "last seen " + new SimpleDateFormat("MMM d 'at' h:mm a", Locale.getDefault())
                .format(new Date(lastSeenMillis));
    }

    public static boolean isSameDay(long firstMillis, long secondMillis) {
        if (firstMillis <= 0 || secondMillis <= 0) return false;
        Calendar c1 = Calendar.getInstance();
        c1.setTimeInMillis(firstMillis);
        Calendar c2 = Calendar.getInstance();
        c2.setTimeInMillis(secondMillis);
        return isSameDay(c1, c2);
    }

    private static boolean isSameDay(Calendar c1, Calendar c2) {
        return c1.get(Calendar.YEAR) == c2.get(Calendar.YEAR)
                && c1.get(Calendar.DAY_OF_YEAR) == c2.get(Calendar.DAY_OF_YEAR);
    }
}
