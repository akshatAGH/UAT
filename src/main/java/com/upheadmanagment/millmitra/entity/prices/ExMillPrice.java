/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity.prices;

import com.upheadmanagment.millmitra.entity.BaseEntity;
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
public class ExMillPrice extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long millId;
    private Long productBagMappingId;

    private BigDecimal unitPricePerQuintal;
    private BigDecimal unitPricePerBag;

    /**
     * Extraction percentage or amount depending on domain.
     */
    private BigDecimal extraction;

    /**
     * Bargain or negotiation adjustment.
     */
    private BigDecimal bargain;

    /**
     * Freight component.
     */
    private BigDecimal freight;

    /**
     * GST percentage or amount.
     */
    private BigDecimal gst;

    // Optional product unit metadata
    private BigDecimal weightPerUnit;

    private BigDecimal noPerUnit;
}

/*
    REALIZATION : Calculate from unitPricePerQuintal * extraction/100
    NET RATE : unitPricePerQuintal + bargain + freight
*/