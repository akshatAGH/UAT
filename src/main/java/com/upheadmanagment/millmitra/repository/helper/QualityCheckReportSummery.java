/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.helper;

import java.math.BigDecimal;

/**
 * QualityCheckReportSummery
 *
 * @author SUNIT MAL
 * @see #QualityCheckReportSummery(Long, BigDecimal, BigDecimal, BigDecimal, BigDecimal, BigDecimal)
 * @since 14-07-25
 */
public record QualityCheckReportSummery(
        Long stateId,
        BigDecimal moisture,
        BigDecimal gluten,
        BigDecimal refraction,
        BigDecimal hectorLiter,
        BigDecimal sedimentationValue
) {
    /**
     * Constructs a new QualityCheckReportSummery with the specified parameters.
     *
     * @param stateId            the ID of the state
     * @param moisture           the moisture content
     * @param gluten             the gluten content
     * @param refraction         the refraction value
     * @param hectorLiter        the hectoliters value
     * @param sedimentationValue the sedimentation value
     * @author SUNIT MAL
     */
    public QualityCheckReportSummery(
            Long stateId,
            BigDecimal moisture,
            BigDecimal gluten,
            BigDecimal refraction,
            BigDecimal hectorLiter,
            BigDecimal sedimentationValue
    ) {
        this.stateId = stateId;
        this.moisture = moisture;
        this.gluten = gluten;
        this.refraction = refraction;
        this.hectorLiter = hectorLiter;
        this.sedimentationValue = sedimentationValue;
    }
}
