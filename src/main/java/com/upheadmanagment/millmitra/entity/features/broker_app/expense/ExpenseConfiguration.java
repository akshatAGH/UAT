/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity.features.broker_app.expense;

import com.upheadmanagment.millmitra.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

/**
 * ExpenseConfiguration entity for managing reimbursement rates per sales person.
 * Each sales person can have different rate per KM and daily allowance.
 * Can only be set/modified by ADMIN users.
 *
 * @author Akshat Garg
 * @since 04-06-26
 */
@EqualsAndHashCode(callSuper = true)
@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
@Entity
@Table(name = "expense_configuration", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"user_id", "deleted"}, name = "uk_user_expense_config")
})
public class ExpenseConfiguration extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long userId;
    private BigDecimal ratePerKm;
    private BigDecimal dailyAllowance;
}

