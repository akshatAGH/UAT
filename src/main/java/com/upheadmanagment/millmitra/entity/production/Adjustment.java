/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity.production;

import com.upheadmanagment.millmitra.entity.BaseEntity;
import com.upheadmanagment.millmitra.entity.settings.Mill;
import com.upheadmanagment.millmitra.entity.settings.ProductBagMapping;
import com.upheadmanagment.millmitra.entity.settings.production.ProductionLine;
import com.upheadmanagment.millmitra.enums.production.AdjustmentType;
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
public class Adjustment extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "product_bag_mapping_id")
    private ProductBagMapping product;

    @ManyToOne
    @JoinColumn(name = "mill_id")
    private Mill mill;

    @ManyToOne
    @JoinColumn(name = "production_line_id")
    private ProductionLine productionLine;

    private String shiftId;

    private BigDecimal quantity;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private AdjustmentType adjustmentType = AdjustmentType.ADD;
}

