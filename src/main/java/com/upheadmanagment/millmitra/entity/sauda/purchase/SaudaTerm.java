/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity.sauda.purchase;

import com.upheadmanagment.millmitra.entity.BaseEntity;
import com.upheadmanagment.millmitra.enums.purchase.SaudaTermEnums;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.envers.Audited;

import java.math.BigDecimal;

@EqualsAndHashCode(callSuper = true)
@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table
@DynamicUpdate
@Audited
public class SaudaTerm extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long bhaavResponseId;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    private SaudaTermEnums.Weightment weightment = SaudaTermEnums.Weightment.GROSS;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    private SaudaTermEnums.FinalWeightment finalWeightment = SaudaTermEnums.FinalWeightment.MILL_WEIGHT;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    private SaudaTermEnums.PaymentTerm paymentTerm = SaudaTermEnums.PaymentTerm.SEVEN_DAYS;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    private SaudaTermEnums.Packing packing = SaudaTermEnums.Packing.JUTE_BAGS;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    private SaudaTermEnums.Freight freight = SaudaTermEnums.Freight.FOR;

    @Builder.Default
    private BigDecimal saudaRetention = BigDecimal.ZERO;
}
