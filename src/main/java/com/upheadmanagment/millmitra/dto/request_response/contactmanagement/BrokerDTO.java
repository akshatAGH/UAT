/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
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
import com.upheadmanagment.millmitra.dto.request_response.sauda.sales.ProductSaudaResponseDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.MillDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.purchase.StateDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.sales.RegionDTO;
import com.upheadmanagment.millmitra.serializer.BigDecimalToIntegerSerializer;
import com.upheadmanagment.millmitra.serializer.NullToEmptyStringSerializer;
import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class BrokerDTO extends BaseDTO {
    @RequireField(message = "Name is required")
    private String name;
    @JsonSerialize(nullsUsing = NullToEmptyStringSerializer.class)
    private String nameHindi;
    private String address;
    @JsonSerialize(nullsUsing = NullToEmptyStringSerializer.class)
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
    private List<ProductSaudaResponseDTO> productSaudaResponses;
    private List<SegmentationDTO> segments;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private List<Long> segmentIds;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private List<PartyDto> associatedParties;

    private Long totalSauda;

    @JsonSerialize(using = BigDecimalToIntegerSerializer.class)
    private BigDecimal totalPrice;

    private String tallyBrokerCode;

    private Long associatedState;
    private StateDTO associatedStateName;
    private Long associatedRegion;
    private RegionDTO associatedRegionName;

    private Long associatedPriceMillForSales;
    private Long associatedPriceMillForPurchase;
    private MillDTO associatedPriceMill;

    private boolean block;
    //    "en" or "hi"
    private String languagePreference;

    private boolean retailer;
}
