/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.inventory;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import com.upheadmanagment.millmitra.enums.inventory.InventoryEnums;
import lombok.*;

import java.math.BigDecimal;

@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Builder
public class InventoryRequestDTO extends BaseDTO {
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String requisitionID;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private InventoryEnums.StockType type;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private InventoryEnums.ApprovalStatus status;

    private String stockKeepingUnit;
    private InventoryDTO inventory;
    private BigDecimal quantity;
    private String quantityType;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private BigDecimal deliveryQuantity;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private BigDecimal usedQuantity;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Long millId;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private BigDecimal partialDeliveryQuantity;

    private String purpose;
    private String forWhom;

    private Long categoryIndex;
    private Long productIndex;
    private Long specsIndex;

    @JsonInclude(JsonInclude.Include.NON_DEFAULT)
    private boolean isRejected;
}
