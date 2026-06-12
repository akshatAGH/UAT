/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity.inventory;

import com.fasterxml.jackson.annotation.JsonManagedReference;
import com.upheadmanagment.millmitra.entity.BaseEntity;
import com.upheadmanagment.millmitra.enums.inventory.InventoryEnums;
import com.upheadmanagment.millmitra.serializer.ListSerializerString;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.SQLRestriction;
import org.hibernate.envers.Audited;
import org.hibernate.envers.NotAudited;

import java.util.List;

@EqualsAndHashCode(callSuper = true)
@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
@Entity
@Table
@DynamicUpdate
@ToString(exclude = {"inventoryRequests"})
@Audited
public class Inventory extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String category;
    private String categoryHindi;
    private String name;
    private String nameHindi;
    private String productSpecs;
    private String productSpecsHindi;
    @Convert(converter = ListSerializerString.class)
    private List<String> make;
    @Convert(converter = ListSerializerString.class)
    private List<String> makeHindi;
    @Column(unique = true)
    private String stockKeepingUnit;
    //    private BigDecimal stockQuantity;
    @Enumerated(EnumType.STRING)
    private InventoryEnums.QuantityType quantityType;

    /**
     * HSN (Harmonised System of Nomenclature) code. Defaults to 1000001 if not provided.
     */
    @Column(length = 50, columnDefinition = "varchar(50) default '1000001'")
    @Builder.Default
    private String hsnCode = "1000001";

    /**
     * Tally stock-item name for this inventory (mirrors ProductBagMapping.tallyItemName).
     */
    private String tallyItemName;

    /**
     * Tally purchase ledger account for this inventory.
     */
    private String tallyPurchaseAccountName;

    @NotAudited
    @OneToMany(mappedBy = "inventory", cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    @SQLRestriction("deleted = false")
    @JsonManagedReference
    private List<InventoryRequest> inventoryRequests;
}