/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  No part of this code may be reproduced, distributed, or transmitted in any form or by any means, including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity;

import com.upheadmanagment.millmitra.enums.DispatchStatus;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@EqualsAndHashCode(callSuper = true)
@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class DispatchDelivery extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long transporterId;
    private Long productSaudaResponseId;

    private BigDecimal freightAmount;
    private BigDecimal vehicleNumber;
    
    private BigDecimal quantityPerUnit;
    private BigDecimal quantityPerBag;

    private String dispatchLocation;
    private LocalDateTime dispatchDate;

    private DispatchStatus status;
}
