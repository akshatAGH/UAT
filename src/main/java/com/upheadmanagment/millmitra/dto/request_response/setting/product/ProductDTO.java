/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.setting.product;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import com.upheadmanagment.millmitra.enums.purchase.form.ArithmeticOperation;
import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ProductDTO extends BaseDTO {
    private String productName;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String productNameHindi;
    private BigDecimal unitPricePerQuintal; // NOT USED
    private BigDecimal unitPricePerBag;// NOT USED

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private BigDecimal quantityPerUnit;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private BigDecimal quantityPerBag;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String type;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private BigDecimal quantity;// NOT USED

    private BigDecimal freightAmount;
    private BigDecimal additionalAmount;
    private BigDecimal totalAmount;
    private BigDecimal saudaAmount;

    private Boolean internalBrand;
    private Boolean chakkiProduct;

    private List<Double> bagWeightList;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Double bagWeight;
    private String productSku;
    private String productSKUHindi;

    private String tallyItemName;
    private String tallySalesAccountName;

    // Optional fields used when updating ProductBagMapping via ProductDTO (update endpoint)
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String subCategoriseName;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private BigDecimal noPerUnit;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Long parentId;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private ArithmeticOperation operation;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private BigDecimal operationValue;
    private BigDecimal gstPercentage;

}