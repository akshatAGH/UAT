/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity.inventory;

import com.upheadmanagment.millmitra.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.envers.Audited;

@EqualsAndHashCode(callSuper = true)
@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
@Entity
@Table(name = "inventory_supplier", indexes = {
        @Index(name = "idx_inventory_supplier_name", columnList = "name"),
        @Index(name = "idx_inventory_supplier_gst_no", columnList = "gstNo"),
        @Index(name = "idx_inventory_supplier_contact_number", columnList = "contactNumber")
})
@DynamicUpdate
@Audited
public class InventorySupplier extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String contactNumber;

    @Column(columnDefinition = "TEXT")
    private String address;

    private String state;

    private String stateCode;

    @Column(unique = true)
    private String gstNo;

    @Column(unique = true)
    private String panNo;
}

