/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.prices.record;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.math.BigDecimal;

public record ProductListForAdditionalExpenses(
        int controllerId,
        Long additionalExpenseId,
        Long regionId,
        Long millId,
        Long productId,
        String productName,
        BigDecimal pricePerQuintal,
        BigDecimal pricePerBag,
        BigDecimal percentage,
        BigDecimal productPricePerQuintal,
        BigDecimal productPricePerBag,
        @JsonInclude(JsonInclude.Include.NON_NULL)
        String productNameHindi
) {
}