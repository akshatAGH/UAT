/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.prices;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import lombok.*;

import java.math.BigDecimal;

@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class PriceChartItemDTO extends BaseDTO {

    /**
     * Reference to ExMillPrice ID.
     */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Long exMillPriceId;

    /**
     * Reference to ProductBagMapping ID.
     */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Long productBagMappingId;

    /**
     * Product name (e.g., "BAKERY MAIDA (KANHA SHYAM) (HDPP BAG)").
     */
    private String product;

    /**
     * Package size (e.g., "50" for 50kg or "20*500GM" for branded).
     */
    private String packageSize;

    /**
     * Price per quintal (100 kg).
     */
    private BigDecimal pricePerQuintal;

    /**
     * Price per unit/bag.
     */
    private BigDecimal pricePerUnit;

    /**
     * GST percentage (only for branded products).
     */
    private BigDecimal gst;

    /**
     * GST amount per unit (only for branded products).
     */
    private BigDecimal gstAmount;

    /**
     * Net price per unit (pricePerUnit + gstAmount for branded).
     */
    private BigDecimal netPricePerUnit;

    /**
     * MRP per unit (user modifiable, initially same as netPricePerUnit).
     */
    private BigDecimal mrpPerUnit;

    /**
     * Flag to identify internal/general product vs branded product.
     */
    private boolean internalBrand;
}

