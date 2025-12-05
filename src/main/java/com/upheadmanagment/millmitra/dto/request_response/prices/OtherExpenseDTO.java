/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.prices;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import lombok.*;

import java.math.BigDecimal;

/**
 * DTO for Other Expense operations (chakki/non-chakki).
 */
@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class OtherExpenseDTO extends BaseDTO {

    /**
     * Mill ID for which this expense is configured.
     */
    private Long millId;

    /**
     * Name of the expense (e.g., PACKING MATERIAL, ELECT EXP, LABOUR COST, etc.)
     */
    private String expenseName;

    /**
     * Price per quintal for bulk products.
     */
    private BigDecimal perQtlBulk;

    /**
     * Flag to distinguish between chakki and non-chakki expenses.
     * true = Chakki product expenses
     * false = Non-chakki/Bulk product expenses
     */
    private Boolean chakki;

    /**
     * Display order for sorting expenses in the UI.
     */
    private Integer displayOrder;
}

