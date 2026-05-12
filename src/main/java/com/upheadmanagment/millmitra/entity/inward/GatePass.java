/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity.inward;

import com.fasterxml.jackson.annotation.JsonManagedReference;
import com.upheadmanagment.millmitra.entity.BaseEntity;
import com.upheadmanagment.millmitra.entity.contactmanagement.Party;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.envers.Audited;
import org.hibernate.envers.NotAudited;

import java.math.BigDecimal;
import java.time.LocalDateTime;


@EqualsAndHashCode(callSuper = true)
@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@ToString(exclude = "supplierEntity")
@Table(name = "gate_pass", indexes = {
        @Index(name = "idx_gate_pass_truck_number", columnList = "truckNumber"),
        @Index(name = "idx_gate_pass_invoice_number", columnList = "invoiceNumber"),
        @Index(name = "idx_gate_pass_supplier", columnList = "supplier")
})
@DynamicUpdate
@Audited
public class GatePass extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String gatePassNumber;

    private String truckNumber;
    private String truckImage;
    private LocalDateTime arrivalDate;
    private LocalDateTime inTime;
    private LocalDateTime actualTime;
    private LocalDateTime exitDateTime;
    private String driverName;
    private String driverImage;
    private String invoiceNumber;
    private LocalDateTime invoiceDate;
    private String invoiceImage;
    private String supplier;
    private Long supplierId;
    private BigDecimal weight;
    private String weightUnit;
    private Integer bags;

    private BigDecimal freightAmount;

    private String arrivalFrom;
    private String parkingStation;
    private boolean assignedToSauda;

    // Read-only relationship mapped via supplierId column.
    @NotAudited
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "supplier_id", referencedColumnName = "id", insertable = false, updatable = false)
    @JsonManagedReference
    private Party supplierEntity;
}
