/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.prices;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import lombok.*;

import java.time.LocalDate;
import java.util.List;

@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class PriceChartDTO extends BaseDTO {

    /**
     * The date for which this price chart is generated.
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate chartDate;

    /**
     * Optional name/title for this price chart.
     */
    private String chartName;

    /**
     * ExMill price IDs for creating price chart (request only).
     * System will separate them into general and branded based on internalBrand flag.
     */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private List<Long> exMillPriceIds;

    /**
     * General products (internal brand products without GST) - Response.
     */
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private List<PriceChartItemDTO> generalProducts;

    /**
     * Branded products (non-internal brand products with GST) - Response.
     */
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private List<PriceChartItemDTO> brandedProducts;
}

