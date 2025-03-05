/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity;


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
public class ShiftReport extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(cascade = CascadeType.PERSIST)
    @JoinColumn(name = "shift_properties_id")
    private ShiftProperties shiftProperties;

    @ManyToOne(cascade = CascadeType.PERSIST)
    @JoinColumn(name = "time_format_id")
    private TimeFormat timeFormat;

    @ManyToOne(cascade = CascadeType.PERSIST)
    @JoinColumn(name = "product_bag_mapping_id")
    private ProductBagMapping product;

    @ManyToOne(cascade = CascadeType.PERSIST)
    @JoinColumn(name = "mill_id")
    private Mill mill;

    @ManyToOne(cascade = CascadeType.PERSIST)
    @JoinColumn(name = "production_line_id")
    private ProductionLine productionLine;

    private BigDecimal quantity;

    private String remarks;

    private boolean chakki;

    private String shiftId;
}
