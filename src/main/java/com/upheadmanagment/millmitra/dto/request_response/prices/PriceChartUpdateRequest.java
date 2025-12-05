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
 * Request DTO for updating PriceChart and its items.
 * Allows updating chart details and modifying MRP or other item fields.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class PriceChartUpdateRequest {

    /**
     * ID of the PriceChart to update (required).
     */
    private Long id;

    /**
     * Optional new chart date.
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate chartDate;

    /**
     * Optional new chart name.
     */
    private String chartName;

    /**
     * List of item updates (for modifying MRP etc.)
     */
    private List<ItemUpdate> itemUpdates;

    /**
     * Optional: Add new ExMillPrice IDs to the chart.
     */
    private List<Long> addExMillPriceIds;

    /**
     * Optional: Add new items with custom MRP values.
     */
    private List<NewItemRequest> addItems;

    /**
     * Optional: Remove item IDs from the chart.
     */
    private List<Long> removeItemIds;

    /**
     * Inner class for updating existing items.
     */
    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Builder
    public static class ItemUpdate {
        /**
         * ID of the PriceChartItem to update.
         */
        private Long itemId;

        /**
         * Updated MRP per unit.
         */
        private BigDecimal mrpPerUnit;

        /**
         * Updated price per unit (optional).
         */
        private BigDecimal pricePerUnit;

        /**
         * Updated price per quintal (optional).
         */
        private BigDecimal pricePerQuintal;
    }

    /**
     * Inner class for adding new items with custom values.
     */
    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Builder
    public static class NewItemRequest {
        /**
         * ExMillPrice ID for this item.
         */
        private Long exMillPriceId;

        /**
         * Custom MRP per unit (optional).
         */
        private BigDecimal mrpPerUnit;

        /**
         * Custom price per unit (optional).
         */
        private BigDecimal pricePerUnit;

        /**
         * Custom price per quintal (optional).
         */
        private BigDecimal pricePerQuintal;
    }
}

