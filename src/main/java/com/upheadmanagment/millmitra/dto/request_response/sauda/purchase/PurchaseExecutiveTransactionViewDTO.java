/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.sauda.purchase;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PurchaseExecutiveTransactionViewDTO {
    private Long saudaBookId;
    private String dealName;
    private String saudaId;

    private int totalTruck;
    private int deliveredTruck;
    private int remainingTruckBalance;

    private BigDecimal totalQuantityTonnage;
    private BigDecimal deliveredQuantityTonnage;
    private BigDecimal remainingQuantityTonnage;

    private SaudaBookDTO transactionDetails;
}
