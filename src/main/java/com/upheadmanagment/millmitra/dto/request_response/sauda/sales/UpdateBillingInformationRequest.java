/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.sauda.sales;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Request DTO for updating only the billing information of a {@code PurchaseOrderInformation}.
 * All non-billing fields are intentionally excluded to prevent accidental mutation.
 *
 * @author SUNIT MAL
 * @since 12-04-26
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UpdateBillingInformationRequest {

    /** Base billing amount before any additions or deductions. */
    private BigDecimal billingAmount;

    /** Freight / transport charge. */
    private BigDecimal freightAmount;

    /** Any additional surcharge amount. */
    private BigDecimal additionalAmount;

    /** Discount value (interpreted according to {@link #discountUnit}). */
    private BigDecimal discount;

    /**
     * Unit/type for the discount, e.g. {@code "Percentage"} or {@code "Amount"}.
     * When {@code null} or blank the existing value is retained.
     */
    private String discountUnit;

    /** GST amount applied on the order. */
    private BigDecimal GST;

    /** Final payable amount after all adjustments. */
    private BigDecimal totalAmount;
}

