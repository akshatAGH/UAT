/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.enums;

import lombok.Getter;

import java.time.LocalDate;
import java.time.LocalTime;

@Getter
public enum CronProperty {
    EVERY_MINUTE("0 0/1 * * * ?"),
    EVERY_HOUR("0 0 * * * ?"),
    EVERY_DAY("0 0 0 * * ?"),
    EVERY_WEEK("0 0 0 ? * MON"),
    EVERY_MONTH("0 0 0 1 * ?"),
    EVERY_YEAR("0 0 0 1 1 ?"),

    CUSTOME_TIME(""),
    CUSTOME_DATE(""),
    CUSTOME_MONTH("");

    private String cronExpression;

    CronProperty(String cronExpression) {
    }

    public static void setCustomTime(LocalTime localTime) {
        String cronExpression = String.format("%d %d %d * * ?",
                localTime.getSecond(),
                localTime.getMinute(),
                localTime.getHour());
        CUSTOME_TIME.setCronExpression(cronExpression);
    }

    public static void setCustomDate(LocalTime time, LocalDate date) {
        String cronExpression = String.format("%d %d %d %d * ?",
                time.getSecond(),
                time.getMinute(),
                time.getHour(),
                date.getDayOfMonth());
        CUSTOME_DATE.setCronExpression(cronExpression);
    }

    public static void setCustomDate(LocalDate date) {
        String cronExpression = String.format("0 0 0 %d * ?",
                date.getDayOfMonth());
        CUSTOME_DATE.setCronExpression(cronExpression);
    }

    public static void setCustomMonth(LocalDate date) {
        String cronExpression = String.format("0 0 0 1 %d ?",
                date.getMonthValue());
        CUSTOME_MONTH.setCronExpression(cronExpression);
    }

    public static void setCustomMonth(int dayOfMonth, LocalDate date) {
        String cronExpression = String.format("0 0 0 %d %d ?",
                dayOfMonth,
                date.getMonthValue());
        CUSTOME_MONTH.setCronExpression(cronExpression);
    }

    public void setCronExpression(String cronExpression) {
        this.cronExpression = cronExpression;
    }


}
