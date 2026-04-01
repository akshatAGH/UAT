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

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;


@EqualsAndHashCode(callSuper = true)
@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table
@DynamicUpdate
@Audited
public class PriceChart extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * The date for which this price chart is generated.
     */
    @Column(nullable = false)
    private LocalDate chartDate;

    /**
     * Optional name/title for this price chart.
     */
    private String chartName;

    /**
     * General products (internal brand products without GST).
     */
    @OneToMany(mappedBy = "priceChart", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<PriceChartItem> generalProducts = new ArrayList<>();

    /**
     * Branded products (non-internal brand products with GST).
     */
    @OneToMany(mappedBy = "priceChartBranded", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<PriceChartItem> brandedProducts = new ArrayList<>();
}
