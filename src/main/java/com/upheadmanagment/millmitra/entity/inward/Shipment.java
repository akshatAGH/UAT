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
import org.hibernate.annotations.SQLRestriction;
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
@Table(name = "shipment", indexes = {
        @Index(name = "idx_shipment_truck_number", columnList = "truckNumber"),
        @Index(name = "idx_shipment_invoice_number", columnList = "invoiceNumber"),
        @Index(name = "idx_shipment_supplier", columnList = "supplier")
})
@DynamicUpdate
@Audited
@SQLRestriction("hidden = false or hidden is null")
public class Shipment extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String truckNumber;
    private String truckImage;
    private LocalDateTime arrivalDate;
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
    private Long saudaId;
    private Long brokerId;
    private Long partyId;

    private String arrivalFrom;
    private String parkingStation;

    @Builder.Default
    @Column(nullable = false)
    private boolean hidden = false;

    // Read-only relationship mapped via supplierId column.
    @NotAudited
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "supplier_id", referencedColumnName = "id", insertable = false, updatable = false)
    @JsonManagedReference
    private Party supplierEntity;
}
