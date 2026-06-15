/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.dispatch;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import com.upheadmanagment.millmitra.dto.request_response.sauda.sales.ProductSaudaResponseDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.MillDTO;
import com.upheadmanagment.millmitra.enums.sales.DeliveryType;
import com.upheadmanagment.millmitra.enums.sales.DispatchStatus;
import com.upheadmanagment.millmitra.enums.sales.DispatchType;
import com.upheadmanagment.millmitra.serializer.BigDecimalToDoubleSerializer;
import com.upheadmanagment.millmitra.serializer.BigDecimalToIntegerSerializer;
import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = true)
public class DispatchDeliveryDTO extends BaseDTO {
    private Long productSaudaResponseId;

    private Long challanId;

    private String senderName;

    private Long brokerId;

    private Long customerId;

    private DispatchType dispatchType;

    private DeliveryType deliveryType;

    private DispatchStatus dispatchStatus;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private List<MillDTO> mills;

    @JsonSerialize(using = BigDecimalToIntegerSerializer.class)
    private BigDecimal loadingCharges;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private ProductSaudaResponseDTO productSaudaResponseDTO;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private List<DeliveryLogDTO> deliveryLog;

//    @JsonInclude(JsonInclude.Include.NON_NULL)
    private DispatchWeightDTO dispatchWeight;

    @JsonSerialize(using = BigDecimalToDoubleSerializer.class)
    private BigDecimal billWeight;

    @JsonSerialize(using = BigDecimalToDoubleSerializer.class)
    private BigDecimal kathaWeight;

    private String biltyNo;
    private Boolean invoice;
    private String tallyVoucherNumber;

    /**
     * POD (Proof of Delivery) image URLs - can be uploaded after delivery
     */
    private List<String> podImageUrls;
}
