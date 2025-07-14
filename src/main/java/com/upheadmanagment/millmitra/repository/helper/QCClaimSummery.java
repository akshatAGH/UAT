/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.helper;

import java.math.BigDecimal;

/**
 * QCClaimSummery
 *
 * @author SUNIT MAL
 * @see #QCClaimSummery(Long, BigDecimal, BigDecimal, BigDecimal, BigDecimal, BigDecimal)
 * @since 14-07-25
 */
public record QCClaimSummery(
        Long stateId,
        BigDecimal moisturePercentage,
        BigDecimal glutenPercentage,
        BigDecimal refractionPercentage,
        BigDecimal hectorLiterPercentage,
        BigDecimal sedimentationValuePercentage
) {
    /**
     * Constructor for QCClaimSummery.
     *
     * @param stateId                      the state ID
     * @param moisturePercentage           the moisture percentage
     * @param glutenPercentage             the gluten percentage
     * @param refractionPercentage         the refraction percentage
     * @param hectorLiterPercentage        the hector liter percentage
     * @param sedimentationValuePercentage the sedimentation value percentage
     */
    public QCClaimSummery(
            Long stateId,
            BigDecimal moisturePercentage,
            BigDecimal glutenPercentage,
            BigDecimal refractionPercentage,
            BigDecimal hectorLiterPercentage,
            BigDecimal sedimentationValuePercentage
    ) {
        this.stateId = stateId;
        this.moisturePercentage = moisturePercentage;
        this.glutenPercentage = glutenPercentage;
        this.refractionPercentage = refractionPercentage;
        this.hectorLiterPercentage = hectorLiterPercentage;
        this.sedimentationValuePercentage = sedimentationValuePercentage;
    }
}
