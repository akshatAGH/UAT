/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.inward;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.BrokerDTO;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.PartyDto;
import com.upheadmanagment.millmitra.dto.request_response.inventory.GodownDTO;
import com.upheadmanagment.millmitra.dto.request_response.inward.claims.Claims;
import com.upheadmanagment.millmitra.dto.request_response.inward.qc.QualityCheckReportDTO;
import com.upheadmanagment.millmitra.dto.request_response.sauda.purchase.SaudaBookDTO;
import com.upheadmanagment.millmitra.enums.TallyStatus;
import com.upheadmanagment.millmitra.enums.purchase.SaudaStatus;
import com.upheadmanagment.millmitra.serializer.BigDecimalToIntegerSerializer;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class InboundingDTO extends BaseDTO {
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    public Long brokerId;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    public Long partyId;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    public Long shipmentId;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    public Long saudaId;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    public Long inwardBagDetailsId;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    public Long initialQualityCheckReportId;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    public Long intermediateQualityCheckReportId;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    public Long inwardWeightId;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    public Long godownId;

    @JsonSerialize(using = BigDecimalToIntegerSerializer.class)
    public BigDecimal paymentAmount;
    @JsonSerialize(using = BigDecimalToIntegerSerializer.class)
    public BigDecimal deductedPaymentAmount;
    public boolean paymentDisplay;
    public boolean claimTriggered;
    public SaudaStatus saudaStatus;
    public LocalDateTime paymentCompletionTime;
    public BigDecimal unloadingCharge;
    public BigDecimal finalWeight;
    public BigDecimal finalGrossWeight;
    public BigDecimal less;
    public BigDecimal additionalDeduction;
    // Added fields for final moisture/refraction and their deduction amounts
    public BigDecimal finalMoisture;
    public BigDecimal finalRefraction;
    public BigDecimal moistureDeduction;
    public BigDecimal reflectionDeduction;
    public BigDecimal shortage;
    public TallyStatus tallyStatus;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    public BrokerDTO broker;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    public PartyDto party;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    public ShipmentDTO shipment;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    public SaudaBookDTO sauda;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    public InwardWeightDTO inwardWeight;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    public QualityCheckReportDTO initialQualityCheckReport;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    public QualityCheckReportDTO intermediateQualityCheckReport;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    public QualityCheckReportDTO finalQualityCheckReport;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    public UnloadingReportDTO unloadingReport;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    public GodownDTO godown;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    public List<Claims> claims;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    public QualityCheckReportDTO avgQualityCheckReport;
    // Bank / payment account information
    private String accountName;
    private String accountNumber;
    private String ifscCode;
    private String bankName;
    private String bankBranch;
    private String bankAddress;
    private String remark;
    private boolean tdsApplicable;
    private BigDecimal rtgsAmount;
    private BigDecimal rateDifference;

    public String biltyNo;
    public String deliveryDestination;
    public String form9R;
    public String form5R;
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS", timezone = "Asia/Kolkata")
    public LocalDateTime form9RDate;
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS", timezone = "Asia/Kolkata")
    public LocalDateTime form5RDate;
    public List<String> inwardDocuments;
    public List<Long> millIds;

    /**
     * Auto-generated receipt / payment-advice number.
     * Format: {prefix}{FY-end-YY}/{NNNN}  e.g. SAP/NW/PA27/0001
     * Prefix is driven by ReceiptInformation.paymentSequence.
     * Read-only: assigned once on first PDF generation and persisted on InboundDetails.
     */
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    public String invoiceNumber;
}
