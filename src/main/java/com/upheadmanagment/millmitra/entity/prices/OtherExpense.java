/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity.prices;

import com.upheadmanagment.millmitra.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.envers.Audited;

import java.math.BigDecimal;

/**
 * Entity to store Other Expenses based on chakki/non-chakki products.
 * This is NOT day-based - stores the current expense configuration.
 * <p>
 * chakki = true  -> Chakki product expenses (e.g., ATTA)
 * chakki = false -> Non-chakki/Bulk product expenses (e.g., MAIDA, SUJI)
 */
@EqualsAndHashCode(callSuper = true)
@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table(uniqueConstraints = {
        @UniqueConstraint(columnNames = {"expense_name", "chakki", "mill_id"})
})
@DynamicUpdate
@Audited
public class OtherExpense extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Mill ID for which this expense is configured.
     */
    @Column(name = "mill_id")
    private Long millId;

    /**
     * Name of the expense (e.g., PACKING MATERIAL, ELECT EXP, LABOUR COST, etc.)
     */
    @Column(name = "expense_name", nullable = false)
    private String expenseName;

    /**
     * Price per quintal for bulk products.
     */
    @Column(name = "per_qtl_bulk")
    private BigDecimal perQtlBulk;

    /**
     * Flag to distinguish between chakki and non-chakki expenses.
     * true = Chakki product expenses
     * false = Non-chakki/Bulk product expenses
     */
    @Column(nullable = false)
    private boolean chakki;

    /**
     * Display order for sorting expenses in the UI.
     */
    private Integer displayOrder;
}

