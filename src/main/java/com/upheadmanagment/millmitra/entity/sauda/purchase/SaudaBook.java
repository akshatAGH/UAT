/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity.sauda.purchase;

import com.upheadmanagment.millmitra.entity.BaseEntity;
import com.upheadmanagment.millmitra.enums.global.ResponseStatus;
import com.upheadmanagment.millmitra.enums.purchase.SaudaStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.SQLRestriction;
import org.hibernate.envers.Audited;
import org.springframework.data.annotation.LastModifiedBy;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@EqualsAndHashCode(callSuper = true)
@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table(indexes = {
        @Index(name = "sauda_id_index", columnList = "saudaId")
})
@DynamicUpdate
@Audited
@SQLRestriction("hidden = false or hidden is null")
public class SaudaBook extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true)
    private String saudaId;
    private BigDecimal quantity;
    private Long bhaavResponseId;
    private Long bhaavId;
    private Long brokerId;
    private Long partyId;
    @LastModifiedBy
    private Long validateBy;
    private int truck;
    private BigDecimal price;
    private LocalDateTime expectedDeliveryDate;
    private Long state;
    @Enumerated(EnumType.STRING)
    private SaudaStatus status;
    private int truckDelivered;
    private BigDecimal lateArrivalAmount;
    @Enumerated(EnumType.STRING)
    private ResponseStatus claimStatus;

    /**
     * When {@code true} this sauda is hidden from the entire application
     * (both mobile app and admin panel). Only ADMIN can toggle this flag
     * via the dedicated visibility endpoint.
     */
    @Builder.Default
    @Column(nullable = false)
    private boolean hidden = false;

    /**
     * Set to {@code true} automatically whenever {@code editDeal()} modifies this sauda.
     * Surfaced in the bhaav-book UI as an "Edited" badge.
     */
    @Builder.Default
    @Column(nullable = false)
    private boolean edited = false;

    /**
     * The price at which this sauda was originally committed.
     * Populated once by {@code commitSaudaGenerate()} and never overwritten by subsequent edits.
     * Allows the UI to display "Original Price → Current Price" when the deal has been edited.
     */
    @Column(precision = 15, scale = 2)
    private BigDecimal originalPrice;
}
