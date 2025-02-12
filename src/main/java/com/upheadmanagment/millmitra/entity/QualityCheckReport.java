/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity;

import com.upheadmanagment.millmitra.enums.QualityCheckType;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@EqualsAndHashCode(callSuper = true)
@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table(name = "quality-check-report")
public class QualityCheckReport extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String saudaId;
    private Long ShipmentId;
    private Long processBy;
    private Long batchNumber;
    private Long elementId;
    private boolean claim;
    private BigDecimal claimAmount;

    @Enumerated(EnumType.STRING)
    private QualityCheckType qualityCheckType;

    private BigDecimal moisture;
    private BigDecimal hectorLiter;
    private BigDecimal refraction;
    private BigDecimal gluten;
    private String glutenType;
    private BigDecimal sedimentationValue;

    private LocalDateTime stateAt;
}
