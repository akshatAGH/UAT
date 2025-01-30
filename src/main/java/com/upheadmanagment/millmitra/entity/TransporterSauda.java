/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity;

import com.upheadmanagment.millmitra.enums.ResponseStatus;
import com.upheadmanagment.millmitra.serializer.ListToJsonConverter;
import com.upheadmanagment.millmitra.serializer.StringListToJsonConverter;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@EqualsAndHashCode(callSuper = true)
@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table
public class TransporterSauda extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long transportRequestId;
    @Column(columnDefinition = "json")
    @Convert(converter = ListToJsonConverter.class)
    private List<Long> transporterId;
    @Column(columnDefinition = "json")
    @Convert(converter = StringListToJsonConverter.class)
    private List<String> truckNumber;
    private int truckCount;
    private Boolean saudaTermAdvancePayment;
    private BigDecimal saudaTermAdvancePaymentAmount;

    @Enumerated(EnumType.STRING)
    private ResponseStatus transporterStatus;
    private BigDecimal transporterRequestFreightRate;

    @Enumerated(EnumType.STRING)
    private ResponseStatus officerStatus;
    private BigDecimal officerRequestFreightRate;

    private Long officerId;
    private LocalDateTime officerResponseTime;

    private boolean isNegotiated;
}
