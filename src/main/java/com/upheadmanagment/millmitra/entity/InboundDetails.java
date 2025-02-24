/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity;

import com.upheadmanagment.millmitra.enums.SaudaStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.DynamicInsert;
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
@Table
@DynamicInsert
@DynamicUpdate
@Audited
public class InboundDetails extends BaseEntity {
    public Long brokerId;
    public Long partyId;
    public Long shipmentId;
    public Long saudaId;
    public Long unloadingReportId;
    public Long initialQualityCheckReportId;
    public Long intermediateQualityCheckReportId;
    public Long inwardWeightId;
    public BigDecimal paymentAmount;
    public BigDecimal deductedPaymentAmount;
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private SaudaStatus saudaStatus = SaudaStatus.QC_NOT_STARTED;
    private LocalDateTime qcStartedAt;

    @Builder.Default
    private int totalClaimCount = 0;
}
