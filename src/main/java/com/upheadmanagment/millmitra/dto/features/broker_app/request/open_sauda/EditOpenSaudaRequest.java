/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.features.broker_app.request.open_sauda;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.upheadmanagment.millmitra.dto.request_response.sauda.sales.EditSaudaProductRequest;
import com.upheadmanagment.millmitra.enums.sales.DeliveryType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Request DTO for a full edit of an Open Sales Sauda.
 *
 * <p>Inherits all header and billing fields from the direct-sauda edit request
 * and adds {@link #totalQuantity}, which controls the open-sauda booking ceiling
 * stored in {@code OpenSalesSauda}.
 *
 * <p>All fields are optional; only non-{@code null} values are applied
 * (partial-update semantics).
 *
 * @author SUNIT MAL
 * @since 14-05-26
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class EditOpenSaudaRequest {

    // ── Party fields ─────────────────────────────────────────────────────────

    /** Set to {@code 0} or negative to clear the broker association. */
    private Long brokerId;

    /** Set to {@code 0} or negative to clear the customer association. */
    private Long customerId;

    private String contactName;
    private String mobileNumber;
    private String supplierName;

    // ── Location / logistics ─────────────────────────────────────────────────

    private Long stateId;
    private Long regionId;
    private String address;
    private DeliveryType deliveryType;

    // ── PO identification ────────────────────────────────────────────────────

    private String purchaseOrderNumber;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS", timezone = "Asia/Kolkata")
    private LocalDateTime purchaseOrderDate;

    // ── Dates (normalised to end-of-day before persistence) ──────────────────

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS", timezone = "Asia/Kolkata")
    private LocalDateTime expectedDeliveryDate;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS", timezone = "Asia/Kolkata")
    private List<LocalDateTime> scheduledDeliveryDate;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS", timezone = "Asia/Kolkata")
    private LocalDateTime saudaExpiry;

    // ── Open-sauda specific ───────────────────────────────────────────────────

    /** New total-quantity ceiling for the open sauda booking. */
    private BigDecimal totalQuantity;

    // ── Billing fields ────────────────────────────────────────────────────────

    private BigDecimal billingAmount;
    private BigDecimal freightAmount;
    private BigDecimal additionalAmount;
    private BigDecimal discount;
    private String discountUnit;
    private BigDecimal GST;
    private BigDecimal totalAmount;

    /**
     * Product lines to create or update in the same request.
     * {@code id} null → create (requires {@code productId}); {@code id} set → update existing line.
     */
    private List<EditSaudaProductRequest> products;

    /**
     * Existing sauda product-line IDs to soft-delete in the same edit request.
     */
    @JsonAlias({"removeProductSaudaIds", "removedProductIds"})
    private List<Long> removedProductSaudaIds;
}
