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
 * Tracks source stock used by repackaging from outsource or internal/branded products.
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
public class RepackagingSourceStockStatement extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long productBagMappingId;
    private Long outsourceMainProductId;

    private BigDecimal opening;
    private BigDecimal production;
    private BigDecimal repackagingIn;
    private BigDecimal dispatch;
    private BigDecimal adjustment;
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

