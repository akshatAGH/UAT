/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity.inventory;

import com.upheadmanagment.millmitra.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.envers.Audited;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * WheatProductionConsumption - Tracks auto-deducted wheat consumed per production shift.
 * <p>
 * Every time production data is saved, the corresponding wheat weight
 * (bags × bag-weight in kg) is accumulated here, keyed by shiftId.
 * This keeps auto-calculated consumption separate from admin-entered
 * data in {@link WheatStockEntity}.
 *
 * @author Mill Mitra
 * @since 11-04-26
 */
@EqualsAndHashCode(callSuper = true)
@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table
@DynamicUpdate
@Audited
public class WheatProductionConsumption extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Calendar date of the shift's start (used for daily/monthly aggregation). */
    private LocalDate consumptionDate;

    /** Shift ID from {@link com.upheadmanagment.millmitra.entity.settings.production.ShiftIdLog}. */
    private String shiftId;

    /** Total wheat consumed (in kg) for this shift, accumulated across all products. */
    private BigDecimal consumedKg;
}

