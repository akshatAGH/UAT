/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity.production;

import com.upheadmanagment.millmitra.entity.BaseEntity;
import com.upheadmanagment.millmitra.entity.settings.OutsourceMainProduct;
import com.upheadmanagment.millmitra.entity.settings.ProductBagMapping;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.envers.Audited;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Repackaging
 *
 * @author SUNIT MAL
 * @since 13-01-26
 */
@EqualsAndHashCode(callSuper = true)
@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table
@DynamicUpdate
@Audited
public class Repackaging extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "outsource_main_product_id")
    private OutsourceMainProduct outsourceMainProduct;

    @ManyToOne
    @JoinColumn(name = "from_product_bag_mapping_id")
    private ProductBagMapping fromProductBagMapping;

    @ManyToOne
    @JoinColumn(name = "to_product_bag_mapping_id")
    private ProductBagMapping toProductBagMapping;

    private BigDecimal mainProductQuantity;
    private BigDecimal repackagedQuantity;
    private BigDecimal inventoryAdjustment;

    private BigDecimal quantity;
    
    private LocalDateTime eventTime;
}