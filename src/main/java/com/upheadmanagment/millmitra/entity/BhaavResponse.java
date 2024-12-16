/*
 *
 *  * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  * including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.entity;

import com.upheadmanagment.millmitra.enums.MassageStatus;
import com.upheadmanagment.millmitra.enums.ResponseStatus;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@EqualsAndHashCode(callSuper = true)
@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table(name = "bhaav_response")
public class BhaavResponse extends BaseEntity{
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long bhaavBookId;
    private Long merchantId;
    private BigDecimal quantity;
    private Long state;

    @Enumerated(EnumType.STRING)
    private ResponseStatus merchantStatus;
    @Enumerated(EnumType.STRING)
    private ResponseStatus approveStatus;

    private BigDecimal merchantRequestPrice;
    private BigDecimal officerNegotiatedPrice;

    private int merchantRequestTruck;
    private int officerNegotiatedTruck;

    private LocalDateTime responseTimeStamps;
    private Long responseBy;
    private boolean inNegotiationProcess;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    private MassageStatus sendMassageStatus=MassageStatus.NONE;

    private LocalDateTime expectedDeliveryDate;
}
