/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity.features.broker_app.goal_planning;

import com.upheadmanagment.millmitra.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

/**
 * MonthlyGoal
 *
 * @author SUNIT MAL
 * @since 12-12-25
 */
@EqualsAndHashCode(callSuper = true)
@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
@Entity
@Table
public class MonthlyGoal extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long salesExecutiveId;

    private Long partyId;

    private Long productBagMappingId;

    private BigDecimal targetAmount;

    private int monthOfYear;

    private int year;
}

/*
public class MonthlyGoal extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long salesExecutiveId;
    private Long partyId;
    private int monthOfYear;
    private int year;
}

public class MonthlyGoalProductBase extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long monthlyGoalId;
    private Long productBagMappingId;
    private BigDecimal targetAmount;
}

 */
