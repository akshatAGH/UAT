/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.sauda.sales;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.upheadmanagment.millmitra.enums.sales.DeliveryType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Request DTO for a full header-level edit of a Direct Sales Sauda
 * ({@code PurchaseOrderInformation}).
 *
 * <p>All fields are optional; only non-{@code null} values are applied
 * (partial-update semantics). Date fields that carry only a date portion are
 * normalised to end-of-day ({@code 23:59:59}) before persistence, matching
 * the behaviour of {@code standardLoanSauda}.
 *
 * @author SUNIT MAL
 * @since 14-05-26
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class EditDirectSaudaRequest {

    private String purchaseOrderNumber;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS", timezone = "Asia/Kolkata")
    private LocalDateTime purchaseOrderDate;

    /** Set to {@code 0} or negative to clear the broker association. */
    private Long brokerId;

    /** Set to {@code 0} or negative to clear the customer association. */
    private Long customerId;

    private String contactName;
    private String mobileNumber;

    private Long stateId;
    private Long regionId;

    private String address;
    private String supplierName;

    private DeliveryType deliveryType;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS", timezone = "Asia/Kolkata")
    private LocalDateTime expectedDeliveryDate;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS", timezone = "Asia/Kolkata")
    private List<LocalDateTime> scheduledDeliveryDate;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS", timezone = "Asia/Kolkata")
    private LocalDateTime saudaExpiry;

    // ── Billing fields (optional; omit if only header needs updating) ────────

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
     * Useful when users remove specific products during sales processing.
     */
    @JsonAlias({"removeProductSaudaIds", "removedProductIds"})
    private List<Long> removedProductSaudaIds;
}
