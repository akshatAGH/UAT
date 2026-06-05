/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.tally;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class TallyInventoryPurchaseRequest {

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate date;

    private String reference;
    private String tallyVoucherNumber;
    private String partyName;
    private String partyState;
    private String partyGstin;
    private String addressLine1;

    private BigDecimal igstRate;
    private BigDecimal sgstRate;
    private BigDecimal cgstRate;

    private List<InventoryTallyProduct> products;

    private Long purchaseOrderId;
    private Long purchaseOrderItemId;
    private Long inventoryId;
}
