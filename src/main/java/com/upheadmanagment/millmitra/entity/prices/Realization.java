/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity.prices;

import com.upheadmanagment.millmitra.entity.BaseEntity;
import com.upheadmanagment.millmitra.enums.sales.MillType;
import com.upheadmanagment.millmitra.enums.sales.RealizationName;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.envers.Audited;

import java.math.BigDecimal;

/**
 * Realization
 *
 * @author SUNIT MAL
 * @since 11-12-25
 */
@EqualsAndHashCode(callSuper = true)
@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table(uniqueConstraints = {
        @UniqueConstraint(columnNames = {"name", "type", "mill_id"})
})
@DynamicUpdate
@Audited
public class Realization extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Mill ID for which this realization is configured.
     */
    @Column(name = "mill_id")
    private Long millId;

    /**
     * Name of the realization.
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "name", nullable = false)
    private RealizationName name;

    /**
     * Type of mill (FLOUR_MILL, PESA_MILL, COMMON).
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "type")
    private MillType type;

    /**
     * Value for the realization.
     */
    @Column(name = "value")
    private BigDecimal value;

    /**
     * Parameter value for the realization.
     */
    @Column(name = "param_value")
    private BigDecimal paramValue;
}

