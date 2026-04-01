/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.prices;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Request DTO for creating a new PriceChart.
 * User provides list of ExMillPrice IDs and the system generates the chart.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class PriceChartCreateRequest {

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
     * List of ExMillPrice IDs to include in the price chart.
     * System will automatically separate them into generalProducts (internalBrand=true)
     * and brandedProducts (internalBrand=false).
     */
    private List<Long> exMillPriceIds;

    /**
     * Optional: Provide items with custom MRP values.
     * If provided, these will override the default calculated MRP.
     */
    private List<ProductItemRequest> items;

    /**
     * Inner class for individual product item request with optional MRP override.
     */
    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Builder
    public static class ProductItemRequest {
        /**
         * ExMillPrice ID for this item.
         */
        private Long exMillPriceId;

        /**
         * Custom MRP per unit (optional, if not provided, netPricePerUnit will be used).
         */
        private BigDecimal mrpPerUnit;
    }
}

