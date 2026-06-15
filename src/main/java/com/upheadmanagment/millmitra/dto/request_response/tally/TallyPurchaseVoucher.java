/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.tally;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.upheadmanagment.millmitra.dto.request_response.inward.claims.Claims;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class TallyPurchaseVoucher {
    private Long inboundId;
    @NotBlank(message = "Party Name is required")
    private String partyName;
    private String partyState;
    @NotBlank(message = "Reference is required")
    private String reference;
    private double rate;
    private double quantity;
    @Pattern(regexp = "^(GROSS|NET)$", message = "Only 'GROSS' or 'NET' are allowed")
    private String grossWeightOrNetWeight;
    private double discount;
    private double soudaRetention;
    private double unloadingCharges;
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate date;
    @NotBlank(message = "Broker Code is required")
    private String brokerCode;
    @NotBlank(message = "Truck Number is required")
    private String truckNumber;
    @NotEmpty(message = "Claims cannot be empty")
    private List<Claims> claims;
    @JsonProperty("godown-location")
    @NotBlank(message = "Godown Location is required")
    private String godownLocation;
    private double less;
    private double otherDedication;
    private double tdsAmount;
    private double rtgsAmount;
    // Fields matching generatePaymentAdvicePDF data points
    private double finalGrossWeight;
    private double advanceDeducted;
    private double tdsPercentage;
    private boolean tdsApplicable;
    private String brokerName;
    private String supplierName;
    private String panNumber;
    private String ifscCode;
    private String accountNumber;
    private String bankBranch;
    private String bankAddress;
    private String bankName;
    private String saudaId;
    private double asPerPartyWeight; //shipment.weight
    private double asPerUsWeight; //inwardWeight.netweight + inwardWeight.extraWeight
    private Double rateDifference;

    private String deliveryDestination;
    private String biltyNo;
    private Integer bags;
    private String form9R;
    private String form5R;
    private String narration;
    private String invoiceNumber;  // from Shipment entity
    private String tallyVoucherNumber;
    private LocalDate invoiceDate;
    private LocalDate form9RDate;
    private LocalDate form5RDate;

}