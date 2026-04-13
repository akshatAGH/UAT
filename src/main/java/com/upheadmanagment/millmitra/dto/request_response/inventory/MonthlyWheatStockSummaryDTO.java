/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.inventory;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Monthly wheat stock summary DTO.
 * Aggregates daily WheatStockEntity records + auto-production consumption
 * for a given month, with admin-input moisture deduction.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class MonthlyWheatStockSummaryDTO {

    private int year;
    private int month;
    private String monthName;

    /** Opening stock carried forward from the last day of the previous month. */
    private BigDecimal openingStock;

    /** Total wheat received during the month. */
    private BigDecimal received;

    /** Manual consumed values entered by admin in WheatStockEntity records. */
    private BigDecimal manualConsumed;

    /** Auto-calculated wheat consumed from production entries (bags × bag-weight kg). */
    private BigDecimal productionConsumed;

    /** manualConsumed + productionConsumed */
    private BigDecimal totalConsumed;

    /** Net admin adjustment for the month (sum of WheatStockEntity.adjustment fields). */
    private BigDecimal adjustment;

    /** Moisture percentage entered by admin (e.g. 2.50 for 2.50%). */
    private BigDecimal moisturePercentage;

    /** Moisture loss in kg = closingBeforeMoisture × (moisturePercentage / 100). */
    private BigDecimal moistureDeductionKg;

    /** Final closing = openingStock + received − totalConsumed + adjustment − moistureDeductionKg */
    private BigDecimal closingStock;
}

