/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.tally;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class TallySalesRequest {
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime date;

    private String reference;
    private String tallyVoucherNumber;

    // Party / Bill-To information
    private String partyName;
    private String partyLedger;
    private String partyGstin;
    private String partyPincode;
    private String addressLine1;
    private String addressLine2;
    private String stateName;
    private String billToPlace;
    private String shipToPlace;

    // Consignee (Ship-To) information
    private String consigneeState;
    private String consigneePincode;
    private String consigneeGstin;

    // Transport / dispatch information
    private String truckNumber;
    private String biltyNo;
    private String shippedBy;
    private String transporterName;
    private String destination;
    private String distance;
    private String ewayBillNumber;

    // Payment terms
    private String dueDateDays;

    // Tax information
    private BigDecimal igstRate;
    private String outputTaxLedger;

    // Broker
    private String brokerCode;

    // Products
    private List<Products> products;

    private boolean isInvoice;
}

