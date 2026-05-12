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
import org.hibernate.annotations.JoinColumnOrFormula;
import org.hibernate.annotations.JoinColumnsOrFormulas;
import org.hibernate.annotations.JoinFormula;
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

    // Map supplierEntity by comparing supplier (Shipment) to name (Party) in a case-insensitive way
    // Use Hibernate's JoinFormula to avoid creating any DB foreign key/column and perform the join using SQL subquery.
    // NotAudited because Envers doesn't support @JoinFormula
    @NotAudited
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumnsOrFormulas({
            @JoinColumnOrFormula(formula = @JoinFormula(value = "(SELECT p.id FROM party p WHERE " +
                    "(p.name IS NOT NULL AND LOWER(p.name) = LOWER(supplier)) OR " +
                    "(p.tally_party_ledger IS NOT NULL AND LOWER(p.tally_party_ledger) = LOWER(supplier)) " +
                    "LIMIT 1)", referencedColumnName = "id"))

    })
    @JsonManagedReference
    private Party supplierEntity;
}