package com.upheadmanagment.millmitra.entity.features.broker_app.expense;

import com.upheadmanagment.millmitra.entity.BaseEntity;
import com.upheadmanagment.millmitra.enums.features.ExpenseStatus;
import com.upheadmanagment.millmitra.enums.features.ExpenseType;
import com.upheadmanagment.millmitra.enums.features.ModeOfTravel;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@EqualsAndHashCode(callSuper = true)
@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
@Entity
@Table
public class Expense extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long userId;
    private LocalDate expenseDate;
    @Enumerated(EnumType.STRING)
    private ExpenseType expenseType;
    @Enumerated(EnumType.STRING)
    private ExpenseStatus expenseStatus;
    private BigDecimal amount;
    private String remarks;
    private String imageUrl;
    @Enumerated(EnumType.STRING)
    private ModeOfTravel modeOfTravel;
    private Integer kms;
    private Long routeId;

}
