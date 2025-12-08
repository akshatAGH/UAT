/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity.inventory;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.upheadmanagment.millmitra.entity.BaseEntity;
import com.upheadmanagment.millmitra.enums.inventory.InventoryEnums;
import com.upheadmanagment.millmitra.serializer.ListSerializerLong;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.envers.Audited;

import java.math.BigDecimal;
import java.util.List;

@EqualsAndHashCode(callSuper = true)
@Data
@Builder
@Entity
@Table
@NoArgsConstructor
@AllArgsConstructor
@DynamicUpdate
@Audited
public class InventoryRequest extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String requisitionID;
    @ManyToOne
    @JoinColumn(name = "inventory_id", referencedColumnName = "id")
    @JsonBackReference
    private Inventory inventory;

    @Enumerated(EnumType.STRING)
    private InventoryEnums.StockType type;

    @Column(name = "request_status", length = 50)
    @Enumerated(EnumType.STRING)
    private InventoryEnums.ApprovalStatus requestStatus;
    private BigDecimal quantity;
    private String stockKeepingUnit;
    @Enumerated(EnumType.STRING)
    private InventoryEnums.QuantityType quantityType;
    @Column(columnDefinition = "json")
    @Convert(converter = ListSerializerLong.class)
    private List<Long> millIds;
    private boolean urgent;
    private String purpose;
    private String forWhom;
    private String department;
    private String employeeName;

    @Builder.Default
    private Long categoryIndex = -1L;
    @Builder.Default
    private Long productIndex = -1L;
    @Builder.Default
    private Long specsIndex = -1L;
}
