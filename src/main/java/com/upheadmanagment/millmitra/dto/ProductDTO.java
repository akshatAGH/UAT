/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.upheadmanagment.millmitra.serializer.BigDecimalToIntegerSerializer;
import lombok.*;

import java.math.BigDecimal;

@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ProductDTO extends BaseDTO {
    private String productName;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String productNameHindi;
    private BigDecimal unitPricePerQuintal;
    private BigDecimal unitPricePerBag;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private BigDecimal quantityPerUnit;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private BigDecimal quantityPerBag;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String type;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private BigDecimal quantity;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private BigDecimal freightAmount;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private BigDecimal additionalAmount;
}

