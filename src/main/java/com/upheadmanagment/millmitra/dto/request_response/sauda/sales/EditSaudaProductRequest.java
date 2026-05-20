/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.sauda.sales;

import com.fasterxml.jackson.annotation.JsonAlias;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Product line payload for {@code PUT …/purchase-order/{id}/edit} and open-sauda edit.
 *
 * <ul>
 *   <li>{@code id} {@code null} + {@code productId} set → create a new {@code DirectSaudaProduct} line.</li>
 *   <li>{@code id} set → update the existing line (partial fields).</li>
 * </ul>
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class EditSaudaProductRequest {

    /**
     * Existing {@code DirectSaudaProduct} id (same as {@code productSaudaId} in GET response).
     * {@code null} or {@code <= 0} means create a new line.
     */
    @JsonAlias("productSaudaId")
    private Long id;

    /** {@code ProductBagMapping} id; required when {@code id} is {@code null}. */
    private Long productId;

    private Long outsourceMainProductId;
    private BigDecimal quantityPerUnit;
    private BigDecimal quantityPerBag;
    private BigDecimal productUnitPrice;
    private BigDecimal freightAmount;
    private BigDecimal additionalAmount;
}
