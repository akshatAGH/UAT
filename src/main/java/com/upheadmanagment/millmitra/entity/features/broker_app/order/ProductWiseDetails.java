/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity.features.broker_app.order;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.upheadmanagment.millmitra.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

/**
 * ProductWiseDetails
 *
 * @author SUNIT MAL
 * @since 05-01-26
 */
@EqualsAndHashCode(callSuper = true)
@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
@Entity
@Table(uniqueConstraints = {
        @UniqueConstraint(columnNames = {"orderId", "productBagMappingId"}, name = "UK_order_product_mapping")
})
public class ProductWiseDetails extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonBackReference
    private Long orderId;

    private Long productBagMappingId;

    private Integer quantity;

    private BigDecimal unitRate;

    private BigDecimal payableAmount;
}
