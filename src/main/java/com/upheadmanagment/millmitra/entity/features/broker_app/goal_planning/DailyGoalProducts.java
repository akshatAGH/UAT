/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity.features.broker_app.goal_planning;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.upheadmanagment.millmitra.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

/**
 * DailyGoalProducts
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
public class DailyGoalProducts extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "daily_goal_id", nullable = false)
    @JsonBackReference
    private DailyGoal dailyGoal;

    private Long productBagMappingId;

    private BigDecimal quantity;
}
