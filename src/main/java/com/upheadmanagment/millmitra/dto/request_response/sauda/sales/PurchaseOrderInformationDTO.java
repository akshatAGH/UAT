/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.sauda.sales;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import com.upheadmanagment.millmitra.dto.request_response.auth.UserDTO;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.BrokerDTO;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.CustomerDto;
import com.upheadmanagment.millmitra.dto.request_response.sauda.record.DirectProductRequest;
import com.upheadmanagment.millmitra.dto.request_response.setting.product.ProductBagMappingDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.purchase.StateDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.sales.RegionDTO;
import com.upheadmanagment.millmitra.enums.sales.DeliveryType;
import com.upheadmanagment.millmitra.serializer.BigDecimalToDoubleSerializer;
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
public class PurchaseOrderInformationDTO extends BaseDTO {

    private Long productSaudaResponseId;
    private String purchaseOrderNumber;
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
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Long regionId;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private StateDTO state;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private RegionDTO region;
    private String address;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private List<DirectProductRequest> productRequests;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private List<ProductBagMappingDTO> product;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private ProductBhaavBookDTO productBhaavBook;

    private BigDecimal billingAmount;
    private BigDecimal freightAmount;
    private BigDecimal additionalAmount;
    private BigDecimal discount;
    private String discountUnit;
    private BigDecimal GST;
    private BigDecimal totalAmount;

    private String supplierName;

    @Enumerated(EnumType.STRING)
    private DeliveryType deliveryType;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS", timezone = "Asia/Kolkata")
    private LocalDateTime expectedDeliveryDate;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS", timezone = "Asia/Kolkata")
    private List<LocalDateTime> scheduledDeliveryDate;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS", timezone = "Asia/Kolkata")
    private LocalDateTime saudaExpiry;

    private ProductSaudaTermDTO saudaTerm;
    private String type;
    private boolean networkSauda;
    private boolean swapSauda;
    private String saudaId;
    private boolean hidden;
    private boolean openSauda;
    private BigDecimal totalQuantity;
    @JsonSerialize(using = BigDecimalToDoubleSerializer.class)
    private BigDecimal totalQuantityInQuintals;
    @JsonSerialize(using = BigDecimalToDoubleSerializer.class)
    private BigDecimal dispatchedQuantityInQuintals;
    @JsonSerialize(using = BigDecimalToDoubleSerializer.class)
    private BigDecimal challanQuantityInQuintals;
    @JsonSerialize(using = BigDecimalToDoubleSerializer.class)
    private BigDecimal balanceQuantityInQuintals;

    private UserDTO officer;
    private List<com.upheadmanagment.millmitra.dto.request_response.challan.DeliveryChallanDTO> challans;
}
