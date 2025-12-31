package com.upheadmanagment.millmitra.dto.features.broker_app.response.expense;

import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import com.upheadmanagment.millmitra.enums.features.ExpenseType;
import lombok.*;

import java.math.BigDecimal;

@EqualsAndHashCode(callSuper = true)
@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
public class ExpenseResponse extends BaseDTO {
    private Long id;
    private ExpenseType expenseType;
    private BigDecimal amount;
    private String remarks;
    private String imageUrl;
}
