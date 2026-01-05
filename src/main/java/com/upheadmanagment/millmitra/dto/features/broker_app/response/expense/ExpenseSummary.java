package com.upheadmanagment.millmitra.dto.features.broker_app.response.expense;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import lombok.*;

import java.math.BigDecimal;

@EqualsAndHashCode(callSuper = true)
@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ExpenseSummary extends BaseDTO {

    private BigDecimal totalExpenses;
    private BigDecimal pendingReimbursement;
    private BigDecimal reimbursed;
}
