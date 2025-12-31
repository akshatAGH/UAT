package com.upheadmanagment.millmitra.dto.features.broker_app.request.expense;

import com.upheadmanagment.millmitra.enums.features.ExpenseType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
public class ExpenseRequest {
    private Long id;
    private ExpenseType expenseType;
    private BigDecimal amount;
    private String remarks;
    private String imageUrl;
}

