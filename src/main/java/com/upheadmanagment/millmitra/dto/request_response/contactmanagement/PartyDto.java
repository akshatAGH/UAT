/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.contactmanagement;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.upheadmanagment.millmitra.annotation.RequireField;
import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import com.upheadmanagment.millmitra.dto.request_response.sauda.purchase.BhaavResponseDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.MillDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.purchase.StateDTO;
import com.upheadmanagment.millmitra.serializer.BigDecimalToIntegerSerializer;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
public class PartyDto extends BaseDTO {
    @RequireField(message = "Name is required")
    private String name;
    private String nameHindi;
    private String address;
    private String addressHindi;
    private String contactNumber;
    private boolean isFavourite;
    private String profileImage;
    @RequireField(message = "Whatsapp number is required")
    private String whatsappNumber;
    private String email;
    @RequireField(message = "State is required")
    private String state;
    private String stateHindi;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private List<String> allowActions;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private boolean smsSent;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private BhaavResponseDTO saudaResponse;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @RequireField(message = "Send Broker Ids or Empty List. Null is not allowed")
    private List<Long> brokerIds;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private List<BrokerDTO> brokers;
    private List<SegmentationDTO> segments;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private List<Long> segmentIds;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Boolean distributor;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Boolean retailer;

    private Long totalSauda;

    @JsonSerialize(using = BigDecimalToIntegerSerializer.class)
    private BigDecimal totalPrice;

    private String tallyPartyLedger;
    private String tallyPartyState;

    private Long associatedState;
    private StateDTO associatedStateName;
    private Long associatedPriceMillForPurchase;
    private MillDTO associatedPriceMill;

    private boolean block;
    private String languagePreference;
    private String panNumber;
    private Double tdsPercentage;

    // Bank / payment account information
    private String accountName;
    private String accountNumber;
    private String ifscCode;
    private String bankName;
    private String bankBranch;
    private String bankAddress;
}
