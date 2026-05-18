/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.challan;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class BatchUpdateChallanItemUnitPriceRequest {
    private List<BatchItemUnitPriceUpdate> items;

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Builder
    public static class BatchItemUnitPriceUpdate {
        private Long itemId;
        /** Unit price per Quintal. */
        private BigDecimal unitPrice;
        /** Unit price per Bag. */
        private BigDecimal unitPriceInBags;
        private BigDecimal quantityToDispatch;
        private BigDecimal quantityToDispatchInBags;
    }
}


