package com.crownprodcutions.bpn.utils;

import java.util.Calendar;

public final class TimeGreetingHelper {
    private TimeGreetingHelper() {}

    public static String getGreetingForCurrentTime() {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (hour >= 5 && hour < 12) {
            return "Good morning";
        } else if (hour >= 12 && hour < 17) {
            return "Good afternoon";
        } else if (hour >= 17 && hour < 22) {
            return "Good evening";
        }
        return "Welcome back";
    }
}
