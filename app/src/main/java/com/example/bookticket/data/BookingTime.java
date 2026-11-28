package com.example.bookticket.data;

public final class BookingTime {
    public static final long HOLD_MILLIS = 10 * 60 * 1000L;

    private BookingTime() {}

    public static long remaining(long expiresAt, long now) {
        return Math.max(0, expiresAt - now);
    }

    public static long displaySeconds(long remainingMillis) {
        return (remainingMillis + 999) / 1000;
    }
}
