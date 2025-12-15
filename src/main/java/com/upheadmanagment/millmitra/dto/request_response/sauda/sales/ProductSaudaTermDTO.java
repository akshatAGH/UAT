/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.sauda.sales;

import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import com.upheadmanagment.millmitra.enums.sales.LoadingChargesState;
import com.upheadmanagment.millmitra.enums.sales.ProductDiscountState;
import lombok.*;

import java.math.BigDecimal;

@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ProductSaudaTermDTO extends BaseDTO {
    private Long productSaudaResponseId;
    private int paymentDays;
    private boolean advancePayment;
    private LoadingChargesState loadingChargesState;
    private ProductDiscountState productDiscountState;
    private BigDecimal discount;
    private String discountUnit;
    private String remarks;
}
