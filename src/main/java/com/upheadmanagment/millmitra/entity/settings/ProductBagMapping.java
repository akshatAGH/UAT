/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity.settings;

import com.upheadmanagment.millmitra.entity.BaseEntity;
import com.upheadmanagment.millmitra.enums.purchase.form.ArithmeticOperation;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.envers.Audited;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@EqualsAndHashCode(callSuper = true)
@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table
@DynamicUpdate
@Audited
public class ProductBagMapping extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String subCategoriseName;
    private BigDecimal noPerUnit;

    @ManyToOne
    @JoinColumn(name = "product_id")
    private Products product;

    private Double bagWeight;
    private boolean internalBrand;
    private boolean chakkiProduct;
    private String tallyItemName;
    private String tallySalesAccountName;

    private BigDecimal gstPercentage;

    @ManyToOne
    @JoinColumn(name = "parent_id")
    private ProductBagMapping parentProductBagMapping;

    @Enumerated(EnumType.STRING)
    private ArithmeticOperation operation;

    private BigDecimal operationValue;

    private LocalDateTime eventTime;

    @PrePersist
    @PreUpdate
    private void defaultNoPerUnit() {
        if (noPerUnit == null || noPerUnit.compareTo(BigDecimal.ZERO) <= 0) {
            noPerUnit = BigDecimal.ONE;
        }
    }
}
