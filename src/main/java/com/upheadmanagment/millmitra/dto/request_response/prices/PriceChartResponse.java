/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.prices;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Response DTO for PriceChart in the expected format.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class PriceChartResponse {

    private Long id;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate chartDate;

    private String chartName;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS", timezone = "Asia/Kolkata")
    private LocalDateTime createdAt;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS", timezone = "Asia/Kolkata")
    private LocalDateTime updatedAt;

    private List<ExpenseChartSection> expenseChart;

    /**
     * Section wrapper for expense chart.
     */
    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Builder
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ExpenseChartSection {
        private List<GeneralProductItem> generalProducts;
        private List<BrandedProductItem> brandedProduct;
    }

    /**
     * General product item (internal brand without GST).
     */
    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Builder
    public static class GeneralProductItem {
        private Long id;
        private Long exMillId;
        private String product;
        private String packageSize;
        private java.math.BigDecimal pricePerQuintal;
        private java.math.BigDecimal pricePerUnit;
    }

    /**
     * Branded product item (non-internal brand with GST).
     */
    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Builder
    public static class BrandedProductItem {
        private Long id;
        private String product;
        private String packageSize;
        private java.math.BigDecimal pricePerUnit;
        private java.math.BigDecimal pricePerQuintal;
        private java.math.BigDecimal gst;
        private java.math.BigDecimal netPricePerUnit;
        private java.math.BigDecimal mrpPerUnit;
    }
}

