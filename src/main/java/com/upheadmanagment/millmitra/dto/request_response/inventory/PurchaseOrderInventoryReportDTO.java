/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.inventory;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Report DTO that represents the <b>latest</b> purchase price information
 * for each inventory item, grouped by inventory.
 *
 * <p>Used by:
 * {@code GET /api/v1/mill-mitra/inventory/purchase-orders/report/stock}</p>
 *
 * @author SUNIT MAL
 * @since 28-04-26
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.ALWAYS)
public class PurchaseOrderInventoryReportDTO {

    /**
     * Inventory master ID
     */
    private Long inventoryId;

    /**
     * Inventory item name
     */
    private String inventoryName;

    /**
     * Stock Keeping Unit (SKU)
     */
    private String stockKeepingUnit;

    /**
     * Tally item name configured on the inventory master
     */
    private String tallyItemName;

    /**
     * Tally purchase account configured on the inventory master
     */
    private String tallyPurchaseAccountName;

    /**
     * Price per unit from the most recent Purchase Order for this inventory item
     */
    private BigDecimal lastPricePerUnit;

    /**
     * Quantity from the most recent Purchase Order line for this inventory item
     */
    private BigDecimal quantity;

    /**
     * Unit of measurement (e.g. KG, PCS)
     */
    private String quantityUnit;

    /**
     * Total price (quantity × pricePerUnit) from the most recent PO line
     */
    private BigDecimal totalPrice;

    /**
     * Order date of the Purchase Order (date of purchase)
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate orderDate;

    /**
     * Supplier of the Purchase Order
     */
    private InventorySupplierDTO supplier;
}

