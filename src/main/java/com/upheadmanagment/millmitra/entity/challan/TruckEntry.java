/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity.challan;

import com.upheadmanagment.millmitra.entity.BaseEntity;
import com.upheadmanagment.millmitra.enums.challan.TruckEntryStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.envers.Audited;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@EqualsAndHashCode(callSuper = true)
@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table(name = "truck_entry")
@DynamicUpdate
@Audited
public class TruckEntry extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "challan_id", nullable = false)
    private DeliveryChallan deliveryChallan;

    @Column(name = "truck_number", nullable = false)
    private String truckNumber;

    @Column(name = "driver_name")
    private String driverName;

    @Column(name = "driver_phone")
    private String driverPhone;

    @Column(name = "entry_date_time")
    private LocalDateTime entryDateTime;

    @Column(name = "gross_weight")
    private BigDecimal grossWeight;

    @Column(name = "tare_weight")
    private BigDecimal tareWeight;

    @Column(name = "net_weight")
    private BigDecimal netWeight;

    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    private TruckEntryStatus status;

    @Column(name = "dispatcher_id")
    private Long dispatcherId;
}
