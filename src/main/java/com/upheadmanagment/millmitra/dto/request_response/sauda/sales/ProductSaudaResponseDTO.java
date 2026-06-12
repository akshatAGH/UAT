/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.sauda.sales;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import com.upheadmanagment.millmitra.dto.request_response.auth.UserDTO;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.BrokerDTO;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.CustomerDto;
import com.upheadmanagment.millmitra.dto.request_response.setting.product.ProductBagMappingDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.sales.RegionDTO;
import com.upheadmanagment.millmitra.enums.global.MassageStatus;
import com.upheadmanagment.millmitra.enums.sales.DeliveryType;
import com.upheadmanagment.millmitra.enums.sales.ProductResponse;
import com.upheadmanagment.millmitra.serializer.BigDecimalToDoubleSerializer;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = true)
public class ProductSaudaResponseDTO extends BaseDTO {
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String whatsappNumber;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Long ProductBhaavBookId;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Long brokerId;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Long customerId;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Long regionId;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Long responseByUserId;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Long productId;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String regionName;

    @JsonSerialize(using = BigDecimalToDoubleSerializer.class)
    private BigDecimal productUnitPrice;
    @JsonSerialize(using = BigDecimalToDoubleSerializer.class)
    private BigDecimal freightUnitPrice;
    @JsonSerialize(using = BigDecimalToDoubleSerializer.class)
    private BigDecimal additionalExpensivenessPrice;
    @JsonSerialize(using = BigDecimalToDoubleSerializer.class)
    private BigDecimal supplierRequestPrice;
    @JsonSerialize(using = BigDecimalToDoubleSerializer.class)
    private BigDecimal officerNegotiatedPrice;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS", timezone = "Asia/Kolkata")
    private LocalDateTime responseTimeStamps;
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS", timezone = "Asia/Kolkata")
    private LocalDateTime expectedDeliveryDate;

    private String productSaudaId;
    private ProductResponse supplierStatus;
    private ProductResponse officerStatus;
    private MassageStatus sendMassageStatus;
    private DeliveryType deliveryType;
    @JsonSerialize(using = BigDecimalToDoubleSerializer.class)
    private BigDecimal quantityPerQuintal;
    @JsonSerialize(using = BigDecimalToDoubleSerializer.class)
    private BigDecimal quantityPerBag;
    private boolean negotiationProcess;
    private boolean negotiationCommit;
    private boolean directDispatch;
    private String type;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private BrokerDTO broker;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private CustomerDto customer;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private RegionDTO region;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private UserDTO responseBy;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private ProductBhaavBookDTO productBhaavBook; //
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private ProductBagMappingDTO product;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private BigDecimal latestResponsePrice;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private BigDecimal priceForFOR;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private PurchaseOrderInformationDTO purchaseOrderInformation;
    private boolean directRequest;
    private boolean hidden;

    private ProductSaudaTermDTO saudaTerm;
    private boolean openSauda;
    private BigDecimal totalQuantity;
    @JsonSerialize(using = BigDecimalToDoubleSerializer.class)
    private BigDecimal totalQuantityInQuintals;
    @JsonSerialize(using = BigDecimalToDoubleSerializer.class)
    private BigDecimal dispatchedQuantityInQuintals;
    @JsonSerialize(using = BigDecimalToDoubleSerializer.class)
    private BigDecimal balanceQuantityInQuintals;
}
