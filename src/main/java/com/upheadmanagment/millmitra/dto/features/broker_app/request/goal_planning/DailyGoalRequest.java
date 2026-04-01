/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.features.broker_app.request.goal_planning;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * DailyGoalRequest Data Transfer Object for DailyGoal entity.
 *
 * @author SUNIT MAL
 * @since 12-12-25
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DailyGoalRequest {

    private Long id;
    private Long salesExecutiveId;
    private Long routeId;
    private BigDecimal targetAmount;
    private LocalDate goalDate;
    private List<DailyGoalProductRequest> products;
}

