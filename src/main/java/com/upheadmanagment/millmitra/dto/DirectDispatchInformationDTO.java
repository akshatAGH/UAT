/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.upheadmanagment.millmitra.dto.records.DirectProductRequest;
import com.upheadmanagment.millmitra.enums.DeliveryType;
import com.upheadmanagment.millmitra.serializer.BigDecimalToIntegerSerializer;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = true)
public class DirectDispatchInformationDTO extends BaseDTO{

    private Long productSaudaResponseId;
    private Long purchaseOrderNumber;
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS", timezone = "Asia/Kolkata")
    private LocalDateTime purchaseOrderDate;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Long brokerId;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private BrokerDTO broker;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Long customerId;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private CustomerDto customer;
    private String contactName;
    private String mobileNumber;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Long stateId;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private StateDTO state;
    private String address;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private List<DirectProductRequest> productRequests;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private List<ProductDTO> product;

    @JsonSerialize(using = BigDecimalToIntegerSerializer.class)
    private BigDecimal billingAmount;
    @JsonSerialize(using = BigDecimalToIntegerSerializer.class)
    private BigDecimal freightAmount;
    private BigDecimal discount;
    private BigDecimal GST;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private BigDecimal totalAmount;

    @Enumerated(EnumType.STRING)
    private DeliveryType deliveryType;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS", timezone = "Asia/Kolkata")
    private LocalDateTime expectedDeliveryDate;

}
