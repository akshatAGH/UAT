/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

<<<<<<<< HEAD:src/main/java/com/upheadmanagment/millmitra/dto/features/broker_app/request/open_sauda/OpenSaudaRequest.java
package com.upheadmanagment.millmitra.dto.features.broker_app.request.open_sauda;
========
package com.upheadmanagment.millmitra.dto.request_response.sauda.sales;
>>>>>>>> cb03de97fa46e751b87d24bf85fbf36e1b0c14aa:src/main/java/com/upheadmanagment/millmitra/dto/request_response/sauda/sales/PurchaseOrderInformationDTO.java

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
<<<<<<<< HEAD:src/main/java/com/upheadmanagment/millmitra/dto/features/broker_app/request/open_sauda/OpenSaudaRequest.java
import com.upheadmanagment.millmitra.dto.request_response.sauda.record.DirectProductRequest;
import com.upheadmanagment.millmitra.dto.request_response.sauda.sales.ProductSaudaTermDTO;
========
import com.upheadmanagment.millmitra.dto.request_response.setting.product.ProductBagMappingDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.sales.RegionDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.purchase.StateDTO;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.BrokerDTO;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.CustomerDto;
import com.upheadmanagment.millmitra.dto.request_response.sauda.record.DirectProductRequest;
>>>>>>>> cb03de97fa46e751b87d24bf85fbf36e1b0c14aa:src/main/java/com/upheadmanagment/millmitra/dto/request_response/sauda/sales/PurchaseOrderInformationDTO.java
import com.upheadmanagment.millmitra.enums.sales.DeliveryType;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * OpenSaudaRequest
 *
 * @author SUNIT MAL
 * @since 22-01-26
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = true)
public class OpenSaudaRequest extends BaseDTO {

    private Long productSaudaResponseId;
    private Long purchaseOrderNumber;
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS", timezone = "Asia/Kolkata")
    private LocalDateTime purchaseOrderDate;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Long brokerId;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Long customerId;
    private String contactName;
    private String mobileNumber;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Long stateId;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Long regionId;
    private String address;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private List<DirectProductRequest> productRequests;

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
    private LocalDateTime saudaExpiry;

    private ProductSaudaTermDTO saudaTerm;
    private String type;
    private boolean networkSauda;
    private boolean swapSauda;
    private String saudaId;

    private BigDecimal totalQuantity;
}
