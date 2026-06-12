/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.inventory;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.upheadmanagment.millmitra.annotation.RequireField;
import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import com.upheadmanagment.millmitra.enums.inventory.InventoryEnums;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.ALWAYS)
public class PurchaseOrderDTO extends BaseDTO {

    // ── Header ───────────────────────────────────────────────────────────────

    @RequireField(message = "Invoice number is required")
    private String invoiceNumber;

    /**
     * PO number (e.g. PO-2526-001)
     */
    private String poNumber;

    /**
     * Purchase Order date
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate poDate;

    /**
     * Requisition ID this PO was raised from (optional — prefill helper)
     */
    private String requisitionId;
    /**
     * Multiple requisition IDs allowed for a single PO
     */
    private List<String> requisitionIds;

    /**
     * Supplier ID (write)
     */
    @RequireField(message = "Supplier ID is required")
    private Long supplierId;

    /**
     * Supplier snapshot (read-only, returned in response)
     */
    private InventorySupplierDTO supplier;

    @RequireField(message = "Order date is required")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate orderDate;

    private InventoryEnums.PurchaseOrderStatus status;

    private String notes;

    // ── Product Line Items ────────────────────────────────────────────────────

    @RequireField(message = "At least one item is required")
    private List<PurchaseOrderItemDTO> items;

    // ── Billing Information ───────────────────────────────────────────────────

    /**
     * Auto-computed from line items (read-only on response; ignored on create)
     */
    private BigDecimal totalAmount;

    /**
     * SGST % (e.g. 9 for 9%)
     */
    private BigDecimal sgstPercentage;

    /**
     * CGST % (e.g. 9 for 9%)
     */
    private BigDecimal cgstPercentage;

    /**
     * Computed SGST amount (read-only)
     */
    private BigDecimal sgstAmount;

    /**
     * Computed CGST amount (read-only)
     */
    private BigDecimal cgstAmount;

    /**
     * IGST % (e.g. 18 for 18%) — used for inter-state purchases instead of SGST+CGST
     */
    private BigDecimal igstPercentage;

    /**
     * Computed IGST amount (read-only)
     */
    private BigDecimal igstAmount;

    /**
     * totalAmount + sgstAmount + cgstAmount + igstAmount (read-only)
     */
    private BigDecimal totalWithGst;

    /**
     * User-editable Tally voucher number for inventory purchase preview.
     */
    private String tallyVoucherNumber;
}

