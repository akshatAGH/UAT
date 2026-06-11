/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity.sync;

import com.upheadmanagment.millmitra.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.DynamicUpdate;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Entity to store weight sync data received from weighbridge machines.
 * Both grossWeight and tareWeight are nullable — a single push may carry either one.
 *
 * @author SUNIT MAL
 * @since 11-03-26
 */
@EqualsAndHashCode(callSuper = true)
@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table(name = "weight_sync")
@DynamicUpdate
public class WeightSync extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "truck_number", nullable = false, length = 20)
    private String truckNumber;

    @Column(name = "gross_weight", precision = 18, scale = 3)
    private BigDecimal grossWeight;

    @Column(name = "tare_weight", precision = 18, scale = 3)
    private BigDecimal tareWeight;

    @Column(name = "timestamp", nullable = false)
    private LocalDateTime timestamp;

    @Column(name = "shipment_id")
    private Long shipmentId;

    @Column(name = "inward_id")
    private Long inwardId;

    @Column(name = "dispatch_weight_id")
    private Long dispatchWeightId;

    @Column(name = "created_at", updatable = false)
    @CreationTimestamp
    private LocalDateTime createdAt;
}

