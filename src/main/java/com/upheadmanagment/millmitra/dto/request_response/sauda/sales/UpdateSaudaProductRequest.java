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

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UpdateSaudaProductRequest {
    /** New {@code ProductBagMapping} ID to switch this line to a different product. */
    private Long productId;
    /** Outsource / secondary product reference (optional). */
    private Long outsourceMainProductId;
    private BigDecimal quantityPerUnit;
    private BigDecimal quantityPerBag;
    private BigDecimal unitPricePerQuintal;
    private BigDecimal freightAmount;
    private BigDecimal additionalAmount;
}

