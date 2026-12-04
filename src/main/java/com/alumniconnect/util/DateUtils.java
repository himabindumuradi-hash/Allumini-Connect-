package com.alumniconnect.util;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public final class DateUtils {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM yyyy");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd MMM yyyy, h:mm a");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("h:mm a");

    private DateUtils() {
    }

    public static String formatDate(LocalDateTime value) {
        return value == null ? "—" : DATE.format(value);
    }

    public static String formatDateTime(LocalDateTime value) {
        return value == null ? "—" : DATE_TIME.format(value);
    }

    public static String formatTime(LocalDateTime value) {
        return value == null ? "" : TIME.format(value);
    }

    public static String relative(LocalDateTime value) {
        if (value == null) {
            return "";
        }
        Duration duration = Duration.between(value, LocalDateTime.now());
        long seconds = Math.abs(duration.getSeconds());
        boolean past = duration.isNegative() || duration.isZero();
        String suffix = past ? " ago" : " from now";

        if (seconds < 60) {
            return past ? "just now" : "in a moment";
        }
        long minutes = seconds / 60;
        if (minutes < 60) {
            return minutes + (minutes == 1 ? " minute" : " minutes") + suffix;
        }
        long hours = minutes / 60;
        if (hours < 24) {
            return hours + (hours == 1 ? " hour" : " hours") + suffix;
        }
        long days = hours / 24;
        if (days < 30) {
            return days + (days == 1 ? " day" : " days") + suffix;
        }
        long months = days / 30;
        if (months < 12) {
            return months + (months == 1 ? " month" : " months") + suffix;
        }
        long years = days / 365;
        return years + (years == 1 ? " year" : " years") + suffix;
    }
}
