/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.setting.product;

import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import com.upheadmanagment.millmitra.enums.purchase.form.ArithmeticOperation;
import lombok.*;

import java.math.BigDecimal;
import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalDateTime;

@EqualsAndHashCode(callSuper = true)
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ProductBagMappingDTO extends BaseDTO {

    private ProductDTO product;
    private Long productSaudaId;
    private String subCategoriseName;
    private BigDecimal noPerUnit;
    private BigDecimal bagWeight;
    private boolean internalBrand;
    private boolean chakkiProduct;
    private String productSKU;
    private String productSKUHindi;
    private String tallyItemName;
    private String tallySalesAccountName;

    // New fields mapped from entity ProductBagMapping
    // Use parentId instead of nested DTO to avoid recursion and heavy payloads
    private Long parentId;
    private String parentProductSKU;
    private ArithmeticOperation operation;
    private BigDecimal operationValue;

    private BigDecimal gstPercentage;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS", timezone = "Asia/Kolkata")
    private LocalDateTime eventTime;
}
