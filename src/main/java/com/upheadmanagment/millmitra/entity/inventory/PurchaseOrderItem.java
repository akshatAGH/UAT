/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity.inventory;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.upheadmanagment.millmitra.entity.BaseEntity;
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
@Table(name = "purchase_order_item", indexes = {
        @Index(name = "idx_poi_purchase_order_id", columnList = "purchase_order_id"),
        @Index(name = "idx_poi_inventory_id", columnList = "inventory_id")
})
@DynamicUpdate
@Audited
public class PurchaseOrderItem extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "purchase_order_id", nullable = false)
    @JsonBackReference
    private PurchaseOrder purchaseOrder;

    /** The inventory stock item (Inventory master record) */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "inventory_id", nullable = false)
    private Inventory inventory;

    /** The specific requisition line that triggered this item */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "inventory_request_id")
    private InventoryRequest inventoryRequest;

    @Column(nullable = false, precision = 15, scale = 3)
    private BigDecimal quantity;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal pricePerUnit;

    /** Optional discount percentage applied on gross line amount (0-100). */
    @Column(precision = 5, scale = 2)
    private BigDecimal discountPercentage;

    /** Discount amount applied on gross line amount. */
    @Column(precision = 15, scale = 2)
    private BigDecimal discountAmount;

    /** Computed: (quantity × pricePerUnit) - discountAmount */
    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal totalPrice;

    private String quantityUnit;

    /** Free-text remarks for this line item */
    private String remarks;
}

