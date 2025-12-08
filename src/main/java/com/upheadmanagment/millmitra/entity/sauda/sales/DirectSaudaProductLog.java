/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity.sauda.sales;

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
public class DirectSaudaProductLog extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long directSaudaProductId;

    @ManyToOne
    @JoinColumn(name = "purchase_order_information_id", referencedColumnName = "id")
    private PurchaseOrderInformation purchaseOrderInformationId;

    private Long productId;
    private BigDecimal productQuantityPerQuintal;
    private BigDecimal productQuantityPerBag;
    private BigDecimal freightAmount;
    private BigDecimal additionalAmount;
    private BigDecimal unitPricePerQuintal;
    private String type;
}
