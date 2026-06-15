/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity.dispatch;

import com.fasterxml.jackson.annotation.JsonManagedReference;
import com.upheadmanagment.millmitra.entity.BaseEntity;
import com.upheadmanagment.millmitra.entity.contactmanagement.Party;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.JoinColumnOrFormula;
import org.hibernate.annotations.JoinColumnsOrFormulas;
import org.hibernate.annotations.JoinFormula;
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
@ToString(exclude = "customerEntity")
@Table(name = "dispatch_truck_entry", indexes = {
        @Index(name = "idx_dispatch_truck_entry_truck_number", columnList = "truckNumber"),
        @Index(name = "idx_dispatch_truck_entry_challan_number", columnList = "challanNumber"),
        @Index(name = "idx_dispatch_truck_entry_customer", columnList = "customer")
})
@DynamicUpdate
@Audited
public class DispatchTruckEntry extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String entryNumber;

    private String truckNumber;
    private String truckImage;
    private LocalDateTime entryDate;
    private LocalDateTime inTime;
    private LocalDateTime actualTime;
    private LocalDateTime exitDateTime;
    private String driverName;
    private String driverImage;
    private String challanNumber;
    private Long challanId;
    private Long dispatchId;
    private String invoiceNumber;
    private LocalDateTime invoiceDate;
    private String invoiceImage;
    private String customer;
    private Long customerId;
    private BigDecimal weight;
    private String weightUnit;
    private Integer bags;
    private BigDecimal freightAmount;
    private String destination;
    private String parkingStation;
    private boolean assignedToDispatch;

    @NotAudited
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumnsOrFormulas({
            @JoinColumnOrFormula(formula = @JoinFormula(value = "(SELECT p.id FROM party p WHERE " +
                    "(p.name IS NOT NULL AND LOWER(p.name) = LOWER(customer)) OR " +
                    "(p.tally_party_ledger IS NOT NULL AND LOWER(p.tally_party_ledger) = LOWER(customer)) " +
                    "LIMIT 1)", referencedColumnName = "id"))
    })
    @JsonManagedReference
    private Party customerEntity;
}
