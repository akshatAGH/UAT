/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.challan;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.upheadmanagment.millmitra.dto.request_response.sauda.sales.PurchaseOrderInformationDTO;
import com.upheadmanagment.millmitra.enums.sales.DispatchStatus;
import com.upheadmanagment.millmitra.serializer.BigDecimalToDoubleSerializer;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class DeliveryChallanDTO {
    private Long id;
    private String challanNumber;
    private Long saudaId;
    private String saudaNumber;
    private Long millId;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime challanDate;
    private BigDecimal totalQuantity;
    @JsonSerialize(using = BigDecimalToDoubleSerializer.class)
    private BigDecimal totalQuantityInQuintal;
    @JsonSerialize(using = BigDecimalToDoubleSerializer.class)
    private BigDecimal totalAmount;
    private BigDecimal globalQuantity;
    private DispatchStatus status;
    private Boolean notifiedToDispatcher;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime dispatcherNotifiedAt;
    private String remarks;
    private List<ChallanItemDTO> items;
    private PurchaseOrderInformationDTO purchaseOrderInformation;
    @JsonSerialize(using = BigDecimalToDoubleSerializer.class)
    private BigDecimal dispatchedQuantityInQuintals;
    @JsonSerialize(using = BigDecimalToDoubleSerializer.class)
    private BigDecimal balanceQuantityInQuintals;
    @JsonSerialize(using = BigDecimalToDoubleSerializer.class)
    private BigDecimal totalDeliveredQuantity;
    @JsonSerialize(using = BigDecimalToDoubleSerializer.class)
    private BigDecimal challanBalanceQuantity;
}
