/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.enums.global;

import com.upheadmanagment.millmitra.utils.CronExpressionStore;
import lombok.Getter;

@Getter
public enum CronProperty {
    EVERY_SECOND("0/1 * * * * ?"),
    EVERY_MINUTE("0 0/1 * * * ?"),
    EVERY_HOUR("0 0 * * * ?"),
    EVERY_DAY("0 0 0 * * ?"),
    EVERY_WEEK("0 0 0 ? * MON"),
    EVERY_MONTH("0 0 0 1 * ?"),
    EVERY_YEAR("0 0 0 1 1 ?"),

    CUSTOM_TIME(null),
    CUSTOM_DATE(null),
    CUSTOM_MONTH(null);

    private final String defaultCronExpression;

    CronProperty(String cronExpression) {
        this.defaultCronExpression = cronExpression;
    }

    public String getCronExpression() {
        return CronExpressionStore.getExpression(this);
    }
}

