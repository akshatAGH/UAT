/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity.sauda.transport;

import com.upheadmanagment.millmitra.entity.BaseEntity;
import com.upheadmanagment.millmitra.enums.global.ResponseStatus;
import com.upheadmanagment.millmitra.serializer.ListSerializerString;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.envers.Audited;
import org.springframework.data.annotation.LastModifiedBy;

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
@DynamicUpdate
@Audited
public class TransporterSauda extends BaseEntity {
    public boolean TDS;
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long transportRequestId;
    private Long transporterId;
    @Column(columnDefinition = "json")
    @Convert(converter = ListSerializerString.class)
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
    @LastModifiedBy
    private Long officerId;
    private LocalDateTime officerResponseTime;
    private LocalDateTime lastPaymentDate;
    private BigDecimal balance;
    private String remarks;
    private boolean isNegotiated;
    private int negotiationCount;
}
