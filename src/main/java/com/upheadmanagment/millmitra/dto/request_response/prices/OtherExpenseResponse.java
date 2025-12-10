/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.prices;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * Response DTO for Other Expenses grouped by chakki/non-chakki.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class OtherExpenseResponse {

    /**
     * Non-chakki/Bulk product expenses (left table in the image).
     */
    private ExpenseGroup nonChakkiExpenses;

    /**
     * Chakki product expenses (right table in the image).
     */
    private ExpenseGroup chakkiExpenses;

    /**
     * Global expenses applicable to both chakki and non-chakki.
     */
    private ExpenseGroup globalExpenses;

    /**
     * Group of expenses with total.
     */
    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Builder
    public static class ExpenseGroup {
        private List<ExpenseItem> expenses;
        private BigDecimal totalPerQtl;
    }

    /**
     * Individual expense item.
     */
    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Builder
    public static class ExpenseItem {
        private Long id;
        private String expenseName;
        private BigDecimal perQtlBulk;
        private Integer displayOrder;
    }
}

