/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity;

import com.upheadmanagment.millmitra.enums.InventoryEnums;
import com.upheadmanagment.millmitra.serializer.StringListToJsonConverter;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.envers.Audited;

import java.math.BigDecimal;
import java.util.List;

@EqualsAndHashCode(callSuper = true)
@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
@Entity
@Table
@DynamicUpdate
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
    @Convert(converter = StringListToJsonConverter.class)
    private List<String> make;
    @Convert(converter = StringListToJsonConverter.class)
    private List<String> makeHindi;
    @Column(unique = true)
    private String stockKeepingUnit;
    private BigDecimal stockQuantity;
    @Enumerated(EnumType.STRING)
    private InventoryEnums.QuantityType quantityType;
}

