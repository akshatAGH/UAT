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
@Table(name = "sauda_response")
public class SaudaResponse extends BaseEntity{
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long saudaBookId;
    private Long merchantId;
    private String state;
    private BigDecimal quantity;

    @Enumerated(EnumType.STRING)
    private ResponseStatus merchantStatus;
    @Enumerated(EnumType.STRING)
    private ResponseStatus approveStatus;

    private BigDecimal merchantRequestPrice;
    private BigDecimal officerNegotiatedPrice;
    private LocalDateTime responseTimeStamps;
    private Long responseBy;
    private boolean inNegotiationProcess;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    private MassageStatus sendMassageStatus=MassageStatus.NONE;
}
