/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.inventory;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.upheadmanagment.millmitra.annotation.RequireField;
import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import lombok.*;

import java.math.BigDecimal;

@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.ALWAYS)
public class PurchaseOrderItemDTO extends BaseDTO {

    /** Inventory stock item ID (Inventory master) */
    @RequireField(message = "Inventory stock item ID is required")
    private Long inventoryId;

    /** Snapshot name of the inventory item (read-only, populated on response) */
    private String inventoryName;

    /** Snapshot SKU */
    private String stockKeepingUnit;

    /** Requisition line ID this item is sourced from (optional) */
    private Long inventoryRequestId;

    /** Requisition ID (read-only) */
    private String requisitionID;

    @RequireField(message = "Quantity is required")
    private BigDecimal quantity;

    private String quantityUnit;

    @RequireField(message = "Price per unit is required")
    private BigDecimal pricePerUnit;

    /** Optional line discount percentage (0-100). */
    private BigDecimal discountPercentage;

    /** Optional line discount amount. If both percent and amount are sent, request is rejected. */
    private BigDecimal discountAmount;

    /** Computed: (quantity × pricePerUnit) - discountAmount */
    private BigDecimal totalPrice;

    private String remarks;
}

