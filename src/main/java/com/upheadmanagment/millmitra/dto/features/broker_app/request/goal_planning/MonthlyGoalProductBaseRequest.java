/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.features.broker_app.request.goal_planning;

import com.upheadmanagment.millmitra.enums.features.Unit;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * MonthlyGoalProductBaseRequest Data Transfer Object for MonthlyGoalProductBase entity.
 *
 * @author SUNIT MAL
 * @since 12-29-25
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MonthlyGoalProductBaseRequest {

    private Long id;
    private Long monthlyGoalId;
    private Long productBagMappingId;
    private BigDecimal targetAmount;
    private Unit unit;
}
