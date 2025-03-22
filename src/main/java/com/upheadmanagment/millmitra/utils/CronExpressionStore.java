/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.utils;

import com.upheadmanagment.millmitra.enums.CronProperty;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.concurrent.ConcurrentHashMap;

public class CronExpressionStore {
    private static final ConcurrentHashMap<CronProperty, String> customExpressions = new ConcurrentHashMap<>();

    public static void setCustomTime(LocalTime localTime) {
        String cronExpression = String.format("%d %d %d * * ?",
                localTime.getSecond(),
                localTime.getMinute(),
                localTime.getHour());
        customExpressions.put(CronProperty.CUSTOM_TIME, cronExpression);
    }

    public static void setCustomDate(LocalTime time, LocalDate date) {
        String cronExpression = String.format("%d %d %d %d * ?",
                time.getSecond(),
                time.getMinute(),
                time.getHour(),
                date.getDayOfMonth());
        customExpressions.put(CronProperty.CUSTOM_DATE, cronExpression);
    }

    public static void setCustomMonth(LocalDate date) {
        String cronExpression = String.format("0 0 0 1 %d ?",
                date.getMonthValue());
        customExpressions.put(CronProperty.CUSTOM_MONTH, cronExpression);
    }

    public static String getExpression(CronProperty property) {
        return customExpressions.getOrDefault(property, property.getDefaultCronExpression());
    }
}
