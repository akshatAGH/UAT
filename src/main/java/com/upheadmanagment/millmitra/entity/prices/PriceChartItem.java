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
public class PriceChartItem extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Reference to the parent PriceChart for general products.
     */
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "price_chart_id")
    private PriceChart priceChart;

    /**
     * Reference to the parent PriceChart for branded products.
     */
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "price_chart_branded_id")
    private PriceChart priceChartBranded;

    /**
     * Reference to ExMillPrice from which this item was derived.
     */
    private Long exMillPriceId;

    /**
     * Reference to ProductBagMapping for quick lookup.
     */
    private Long productBagMappingId;

    /**
     * Product name (stored for historical reference).
     */
    private String productName;

    /**
     * Package size (e.g., 50 for 50kg bag or "20*500GM" for branded).
     */
    private String packageSize;

    /**
     * Price per quintal (100 kg).
     */
    private BigDecimal pricePerQuintal;

    /**
     * Price per unit/bag.
     */
    private BigDecimal pricePerUnit;

    /**
     * GST percentage (only for branded products, null/zero for general products).
     */
    private BigDecimal gstPercentage;

    /**
     * GST amount per unit (only for branded products).
     */
    private BigDecimal gstAmount;

    /**
     * Net price per unit (pricePerUnit + gstAmount for branded products).
     */
    private BigDecimal netPricePerUnit;

    /**
     * MRP per unit (initially same as netPricePerUnit, user can modify).
     */
    private BigDecimal mrpPerUnit;

    /**
     * Flag to identify if this is an internal/general product or branded product.
     */
    private boolean internalBrand;
}

