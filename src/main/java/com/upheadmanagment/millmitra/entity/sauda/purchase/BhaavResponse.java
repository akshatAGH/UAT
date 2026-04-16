/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity.sauda.purchase;

import com.upheadmanagment.millmitra.entity.BaseEntity;
import com.upheadmanagment.millmitra.enums.global.MassageStatus;
import com.upheadmanagment.millmitra.enums.global.ResponseStatus;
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
@Table(name = "bhaav_response")
@DynamicUpdate
@Audited
@SQLRestriction("hidden = false or hidden is null")
public class BhaavResponse extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long bhaavBookId;
    private Long brokerId;
    private Long partyId;
    private BigDecimal quantity;
    private Long state;

    private BigDecimal priceBookBasePrice;

    @Enumerated(EnumType.STRING)
    private ResponseStatus brokerStatus;
    @Enumerated(EnumType.STRING)
    private ResponseStatus approveStatus;

    private BigDecimal brokerRequestPrice;
    private BigDecimal officerNegotiatedPrice;
    private BigDecimal latestResponsePrice;

    private int brokerRequestTruck;
    private int officerNegotiatedTruck;

    private LocalDateTime responseTimeStamps;
    @LastModifiedBy
    private Long responseBy;
    private boolean inNegotiationProcess;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    private MassageStatus sendMassageStatus = MassageStatus.NONE;

    private LocalDateTime expectedDeliveryDate;

    private Long saudaTermId;

    private int negotiationCount;

    private Long millId;

    @Builder.Default
    @Column(nullable = false)
    private boolean hidden = false;
}
