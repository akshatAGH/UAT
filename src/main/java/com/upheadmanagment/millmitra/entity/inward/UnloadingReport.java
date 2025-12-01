/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity.inward;


import com.upheadmanagment.millmitra.entity.BaseEntity;
import com.upheadmanagment.millmitra.enums.global.ResponseStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.envers.Audited;

import java.math.BigDecimal;

@EqualsAndHashCode(callSuper = true)
@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
@Entity
@Table
@DynamicUpdate
@Audited
public class UnloadingReport extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long shipmentId;

    private Long juteQuality1;
    private Long juteQuality2;
    private Long juteQuality3;
    private Long dankiDamage;
    private Long reza;
    private Long mixedBags;
    private Long plasticBags;
    private Long wetBags;
    private Long totalBags;

    private BigDecimal dankiDamageAcceptedAmount;
    private BigDecimal rezaAcceptedAmount;
    private BigDecimal mixedBagsAcceptedAmount;
    private BigDecimal plasticBagsAcceptedAmount;
    private BigDecimal wetBagsAcceptedAmount;

    @Enumerated(EnumType.STRING)
    private ResponseStatus dankiDamageStatus;
    @Enumerated(EnumType.STRING)
    private ResponseStatus rezaStatus;
    @Enumerated(EnumType.STRING)
    private ResponseStatus mixedBagsStatus;
    @Enumerated(EnumType.STRING)
    private ResponseStatus plasticBagsStatus;
    @Enumerated(EnumType.STRING)
    private ResponseStatus wetBagsStatus;
}
