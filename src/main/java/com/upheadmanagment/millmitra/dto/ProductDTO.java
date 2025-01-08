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
    @JsonSerialize(using = BigDecimalToIntegerSerializer.class)
    private BigDecimal unitPricePerQuintal;
    @JsonSerialize(using = BigDecimalToIntegerSerializer.class)
    private BigDecimal unitPricePerBag;

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Builder
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ProductCustomResponseDTO {
        private String productName;
        @JsonSerialize(using = BigDecimalToIntegerSerializer.class)
        private BigDecimal unitPricePerQuintal;
        @JsonSerialize(using = BigDecimalToIntegerSerializer.class)
        private BigDecimal unitPricePerBag;
    }
}

