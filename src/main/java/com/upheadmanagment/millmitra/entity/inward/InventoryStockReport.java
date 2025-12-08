/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity.inward;

import com.upheadmanagment.millmitra.entity.BaseEntity;
import com.upheadmanagment.millmitra.entity.inventory.Inventory;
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
public class InventoryStockReport extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "inventory_id", referencedColumnName = "id")
    private Inventory inventory;

    @Column(name = "mill_ids", columnDefinition = "json")
    @Convert(converter = ListSerializerLong.class)
    private List<Long> millIds;

    private BigDecimal openingStock;
    private BigDecimal receivedStock;
    private BigDecimal issuedStock;
    private BigDecimal paltiStock;
    private BigDecimal productionStock;
    private BigDecimal unusedStock;
    private BigDecimal shortageStock;
    private BigDecimal excessStock;
}
