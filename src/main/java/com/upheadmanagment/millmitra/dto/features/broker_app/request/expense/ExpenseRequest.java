package com.upheadmanagment.millmitra.dto.features.broker_app.request.expense;

import com.upheadmanagment.millmitra.enums.features.ExpenseType;
import com.upheadmanagment.millmitra.enums.features.ModeOfTravel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
public class ExpenseRequest {
    private Long id;
    private LocalDate expenseDate;
    private ExpenseType expenseType;
    private BigDecimal amount;
    private String remarks;
    private String imageUrl;

    private ModeOfTravel modeOfTravel;
    private Integer kms;

    private Long routeId;
    private Long visitId;
}

