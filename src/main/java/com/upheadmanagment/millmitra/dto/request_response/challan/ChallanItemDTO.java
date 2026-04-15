/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.challan;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ChallanItemDTO {
    private Long id;
    private Long saudaItemId;
    private Long productId;
    private Long outsourceMainProductId;
    private String outsourceProductName;
    private String productName;
    private BigDecimal unitPrice;
    private BigDecimal quantityToDispatch;
    /** Auto-calculated from {@code quantityToDispatch} (Quintal) by the server. */
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private BigDecimal quantityToDispatchInBags;
    private BigDecimal actualDeliveredQuantity;
    private String type;
}
