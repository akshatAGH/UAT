/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity.inward;

import com.upheadmanagment.millmitra.entity.BaseEntity;
import com.upheadmanagment.millmitra.enums.TallyStatus;
import com.upheadmanagment.millmitra.enums.purchase.SaudaStatus;
import com.upheadmanagment.millmitra.serializer.ListSerializerLong;
import com.upheadmanagment.millmitra.serializer.ListSerializerString;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.DynamicInsert;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.SQLRestriction;
import org.hibernate.envers.Audited;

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
@DynamicInsert
@DynamicUpdate
@Audited
@SQLRestriction("hidden = false or hidden is null")
public class InboundDetails extends BaseEntity {
    private Long brokerId;
    private Long partyId;
    private Long godownId;
    private Long shipmentId;
    private Long saudaId;
    private Long unloadingReportId;
    private Long initialQualityCheckReportId;
    private Long intermediateQualityCheckReportId;
    private Long finalQualityCheckReportId;
    private Long inwardWeightId;
    private BigDecimal paymentAmount;
    private BigDecimal deductedPaymentAmount;

    @Column(columnDefinition = "json")
    @Convert(converter = ListSerializerLong.class)
    private List<Long> millIds;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private SaudaStatus saudaStatus = SaudaStatus.QC_NOT_STARTED;
    private LocalDateTime qcStartedAt;

    @Builder.Default
    private int totalClaimCount = 0;

    private BigDecimal unloadingCharge;
    private BigDecimal finalWeight;
    private BigDecimal finalGrossWeight;
    private BigDecimal less;
    private BigDecimal additionalDeduction;
    private boolean tdsApplicable;

    // Added final moisture and refraction fields and their deductions
    private BigDecimal finalMoisture;
    private BigDecimal finalRefraction;
    private BigDecimal moistureDeduction;
    private BigDecimal reflectionDeduction;

    private BigDecimal rtgsAmount;
    private BigDecimal rateDifference;

    private LocalDateTime paymentCompletionTime;

    @Enumerated(EnumType.STRING)
    private TallyStatus tallyStatus;

    private String remark;

    private String biltyNo;
    private String deliveryDestination;
    private String form9R;
    private String form5R;
    private LocalDateTime form9RDate;
    private LocalDateTime form5RDate;

    @Column(columnDefinition = "json")
    @Convert(converter = ListSerializerString.class)
    private List<String> inwardDocuments;

    // Bank / payment account information captured during inbound/payment
    private String accountName;
    private String accountNumber;
    private String ifscCode;
    private String bankName;
    private String bankBranch;
    private String bankAddress;

    /**
     * Auto-generated receipt / payment-advice number.
     * Format: SAP/NW/PA{FY-end-YY}/{4-digit-sequence}
     * e.g. SAP/NW/PA27/0001 for FY 2026-27, first receipt.
     * Assigned once on first PDF generation and persisted.
     */
    private String invoiceNumber;

    @Builder.Default
    @Column(nullable = false)
    private boolean hidden = false;
}
