/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity.purchase.qc;

import com.upheadmanagment.millmitra.entity.BaseEntity;
import com.upheadmanagment.millmitra.enums.purchase.QualityCheckType;
import com.upheadmanagment.millmitra.enums.purchase.form.FormSuffix;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.envers.Audited;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@EqualsAndHashCode(callSuper = true)
@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table(name = "purchase-order-quality-check-report")
@DynamicUpdate
@Audited
public class PurchaseOrderQualityCheckReport extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long purchaseOrderId; // Specific to Purchase Order
    private Long processBy;
    private Long elementId;

    // Claim fields removed as requested

    @Enumerated(EnumType.STRING)
    private QualityCheckType qualityCheckType;

    private BigDecimal moisture;
    @Enumerated(EnumType.STRING)
    private FormSuffix moistureSuffix;
    private BigDecimal hectorLiter;
    @Enumerated(EnumType.STRING)
    private FormSuffix hectorLiterSuffix;
    private BigDecimal refraction;
    @Enumerated(EnumType.STRING)
    private FormSuffix refractionSuffix;
    private BigDecimal gluten;
    @Enumerated(EnumType.STRING)
    private FormSuffix glutenSuffix;
    private String glutenType;
    private BigDecimal sedimentationValue;
    @Enumerated(EnumType.STRING)
    private FormSuffix sedimentationValueSuffix;

    private LocalDateTime stateAt;
}
