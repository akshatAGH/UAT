/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity.inward;

import com.upheadmanagment.millmitra.entity.BaseEntity;
import com.upheadmanagment.millmitra.enums.global.ResponseStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.DynamicInsert;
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
@Table
@DynamicUpdate
@DynamicInsert
@Audited
public class InwardWeight extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long shipmentId;
    private Long SaudaId;
    private LocalDateTime weightTime;
    private BigDecimal grossWeight;
    private BigDecimal tareWeight;
    private BigDecimal extraWeight;
    private BigDecimal netWeight;
    private boolean claimTrigger;
    private BigDecimal acceptedAmount;
    private BigDecimal driverClaimAmount;
    @Enumerated(EnumType.STRING)
    private ResponseStatus claimStatus;
}