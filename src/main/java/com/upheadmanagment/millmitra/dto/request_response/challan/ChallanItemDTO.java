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
    /**
     * Unit price per Quintal.
     * <p>
     * For bag-type products, send either this field or {@link #unitPriceInBags}; the other is
     * auto-calculated on create/update.
     */
    private BigDecimal unitPrice;
    /**
     * Unit price per Bag.
     * <p>
     * <b>Priority rule:</b> same as {@link #quantityToDispatchInBags} — when both unit prices are
     * provided for a bag-type product, the bag price wins and the quintal price is recalculated.
     * When only one price is sent, the missing price is derived from the product bag mapping.
     */
    private BigDecimal unitPriceInBags;
    /** {@code unitPrice × quantity} (quintal) or {@code unitPriceInBags × quantityToDispatchInBags} for bag products. */
    private BigDecimal lineAmount;
    private BigDecimal quantityToDispatch;
    /**
     * Quantity in Bags.
     * <p>
     * <b>Priority rule (create challan):</b>
     * <ul>
     *   <li>If {@code quantityToDispatchInBags} is provided, it takes priority and
     *       {@code quantityToDispatch} (Quintal) is auto-calculated from it.</li>
     *   <li>If only {@code quantityToDispatch} is provided, this field is auto-calculated.</li>
     *   <li>If both are provided, {@code quantityToDispatchInBags} wins and
     *       {@code quantityToDispatch} is recalculated.</li>
     * </ul>
     */
    private BigDecimal quantityToDispatchInBags;
    private BigDecimal actualDeliveredQuantity;
    private String type;
}
