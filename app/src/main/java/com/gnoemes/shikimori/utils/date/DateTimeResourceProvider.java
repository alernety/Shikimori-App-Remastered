package com.gnoemes.shikimori.utils.date;

public interface DateTimeResourceProvider {

    String getTodayMessage();

    String getTomorrowMessage();

    String getCalendarDateFormat();

    String getFallString();

    String getWinterString();

    String getSpringString();

    String getSummerString();

    String getYesterdayMessage();

    String getThisWeekMessage();

    String getDaysAgoString(int days);

    String getWeeksAgoString(int weeks);

    String getMonthsAgoString(int months, boolean onlyWithNums);

    String getYearsAgoString(int years);

    String getHoursAgoString(int hours);

    String getMinutesAgoString(int minutes);

    String getMonthString(int month);
}
