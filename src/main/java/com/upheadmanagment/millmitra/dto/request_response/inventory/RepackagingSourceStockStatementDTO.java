/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.inventory;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.product.OutsourceMainProductDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.product.ProductBagMappingDTO;
import lombok.*;

import java.math.BigDecimal;

@EqualsAndHashCode(callSuper = true)
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class RepackagingSourceStockStatementDTO extends BaseDTO {

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private ProductBagMappingDTO productBagMapping;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private OutsourceMainProductDTO outsourceMainProduct;

    private Long productBagMappingId;
    private Long outsourceMainProductId;

    private BigDecimal opening;
    private BigDecimal production;
    private BigDecimal repackagingIn;
    private BigDecimal dispatch;
    private BigDecimal adjustment;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private BigDecimal closing;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private BigDecimal openingQuantity;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private BigDecimal repackedQuantity;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private BigDecimal usedQuantity;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private BigDecimal inventoryAdjustmentQuantity;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private BigDecimal closeQuantity;

    private String productName;
    private String productSKU;
}

