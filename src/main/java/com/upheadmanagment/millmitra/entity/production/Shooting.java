/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity.production;

import com.upheadmanagment.millmitra.entity.BaseEntity;
import com.upheadmanagment.millmitra.enums.production.Shift;
import com.upheadmanagment.millmitra.serializer.MapSerializerBigDecimalAndBigDecimal;
import com.upheadmanagment.millmitra.serializer.MapSerializerLongAndBigDecimal;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.envers.Audited;

import java.math.BigDecimal;
import java.util.Map;

@EqualsAndHashCode(callSuper = true)
@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
@Entity
@Table
@DynamicUpdate
@Audited
public class Shooting extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;


    @Column(columnDefinition = "json")
    @Convert(converter = MapSerializerLongAndBigDecimal.class)
    private Map<Long, BigDecimal> millBagsQuantity; // Production Line wise electricity consumption.Like: { MillA: 100, MillB: 150 }

    private BigDecimal wholeMeal;
    private BigDecimal cleaning;
    private BigDecimal light;
    private BigDecimal powerFactor;

    private String shiftId;
    private Shift shift;
    private String shootingTime;
    private BigDecimal dryWheatMoisture;
    private BigDecimal wheatMoisture;

    @Column(columnDefinition = "json")
    @Convert(converter = MapSerializerBigDecimalAndBigDecimal.class)
    private Map<BigDecimal, BigDecimal> bagDetails;
}

