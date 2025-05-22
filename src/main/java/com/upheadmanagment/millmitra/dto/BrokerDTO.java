/*
 *  Copyright (c) Uphead Management 2025.  All rights reserved.
 *  No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.upheadmanagment.millmitra.annotation.RequireField;
import com.upheadmanagment.millmitra.serializer.BigDecimalToIntegerSerializer;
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
    private String nameHindi;
    private String address;
    private String addressHindi;
    private String contactNumber;
    private boolean isFavourite;
    private String profileImage;
    @RequireField(message = "Whatsapp number is required")
    private String whatsappNumber;
    @RequireField(message = "State is required")
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Long stateId;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private StateDTO stateName;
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
}
