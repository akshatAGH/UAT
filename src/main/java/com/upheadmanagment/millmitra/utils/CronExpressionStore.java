/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.utils;

import com.upheadmanagment.millmitra.enums.global.CronProperty;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.concurrent.ConcurrentHashMap;

/**
 * This class is responsible for storing and managing custom cron expressions.
 * It provides methods to set and retrieve cron expressions based on different properties.
 */
public class CronExpressionStore {
    /**
     * A thread-safe map to store custom cron expressions.
     * The key is the CronProperty enum, and the value is the corresponding cron expression.
     */
    private static final ConcurrentHashMap<CronProperty, String> customExpressions = new ConcurrentHashMap<>();

    /**
     * Sets a custom cron expression for the specified time.
     *
     * @param localTime The time to set in the cron expression.
     */
    public static void setCustomTime(LocalTime localTime) {
        String cronExpression = String.format("%d %d %d * * ?", localTime.getSecond(), localTime.getMinute(), localTime.getHour());
        customExpressions.put(CronProperty.CUSTOM_TIME, cronExpression);
    }

    /**
     * Sets a custom cron expression for a specific date.
     *
     * @param time The time to set in the cron expression.
     * @param date The date to set in the cron expression.
     */
    public static void setCustomDate(LocalTime time, LocalDate date) {
        String cronExpression = String.format("%d %d %d %d * ?", time.getSecond(), time.getMinute(), time.getHour(), date.getDayOfMonth());
        customExpressions.put(CronProperty.CUSTOM_DATE, cronExpression);
    }

    /**
     * Sets a custom cron expression for a specific month.
     *
     * @param date The date representing the month to set.
     */
    public static void setCustomMonth(LocalDate date) {
        String cronExpression = String.format("0 0 0 1 %d ?", date.getMonthValue());
        customExpressions.put(CronProperty.CUSTOM_MONTH, cronExpression);
    }

    /**
     * Get the cron expression for a specific property.
     * If a custom expression is not set, the default expression is returned.
     *
     * @param property The property for which to get the cron expression.
     */
    public static String getExpression(CronProperty property) {
        return customExpressions.getOrDefault(property, property.getDefaultCronExpression());
    }
}
