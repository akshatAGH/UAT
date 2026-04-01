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

/**
 * StockStatement - Entity for managing final product stock with proper opening/closing balance tracking
 * <p>
 * This entity handles final product stock only (finished goods ready for sale):
 * - Opening stock (carried forward from previous day's closing)
 * - Production (manufactured goods added to stock)
 * - Repackaging In (goods received from repackaging operations - adds to stock)
 * - Dispatch/Sales (goods sold/delivered - reduces stock)
 * - Adjustment (manual stock corrections - can be positive or negative)
 * - Closing stock (calculated: opening + production + repackagingIn - dispatch + adjustment)
 * <p>
 * Note:
 * - repackagingOut is NOT tracked here as it's already accounted for in the source product's stock
 * - consumption is NOT tracked here as this tracks final products, not raw materials
 * - Date is tracked via createdAt field from BaseEntity
 *
 * @author SUNIT MAL
 * @since 13-01-26
 */
@EqualsAndHashCode(callSuper = true)
@Entity
@Getter
@Setter
@ToString
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table
@DynamicUpdate
@Audited
public class StockStatement extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long productBagMappingId;

    // Opening stock - carried forward from previous day's closing
    private BigDecimal opening;

    // Production - finished goods manufactured and added to stock
    private BigDecimal production;

    // Repackaging In - finished goods received from repackaging (e.g., 50kg dalia repacked to 1kg bags)
    private BigDecimal repackagingIn;

    // Dispatch/Sales - goods delivered/sold
    private BigDecimal dispatch;

    // Adjustment - manual stock corrections (can be positive or negative)
    private BigDecimal adjustment;

    // Closing stock - automatically calculated
    // Formula: opening + production + repackagingIn - dispatch + adjustment
    private BigDecimal closing;

    @PrePersist
    @PreUpdate
    public void calculateClosing() {
        BigDecimal safeOpening = opening != null ? opening : BigDecimal.ZERO;
        BigDecimal safeProduction = production != null ? production : BigDecimal.ZERO;
        BigDecimal safeRepackagingIn = repackagingIn != null ? repackagingIn : BigDecimal.ZERO;
        BigDecimal safeDispatch = dispatch != null ? dispatch : BigDecimal.ZERO;
        BigDecimal safeAdjustment = adjustment != null ? adjustment : BigDecimal.ZERO;

        this.closing = safeOpening.add(safeProduction).add(safeRepackagingIn).subtract(safeDispatch).add(safeAdjustment);
    }
}