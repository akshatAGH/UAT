/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.features.broker_app.response.goal_planning;

import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.product.ProductBagMappingDTO;
import com.upheadmanagment.millmitra.enums.features.Unit;
import lombok.*;

import java.math.BigDecimal;

/**
 * MonthlyGoalProductBaseResponse Data Transfer Object for MonthlyGoalProductBase entity.
 *
 * @author SUNIT MAL
 * @since 12-29-25
 */
@EqualsAndHashCode(callSuper = true)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MonthlyGoalProductBaseResponse extends BaseDTO {

    private Long monthlyGoalId;
    private ProductBagMappingDTO productBagMapping;
    private BigDecimal targetAmount;
    private BigDecimal previousMonthTargetAmount;
    private Long productBagMappingId;
    private Unit unit;
    private BigDecimal achievedGoal;
}
