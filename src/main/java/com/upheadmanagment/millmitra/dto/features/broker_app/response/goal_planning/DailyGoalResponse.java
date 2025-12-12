/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.features.broker_app.response.goal_planning;

import com.upheadmanagment.millmitra.dto.features.broker_app.response.route.RoutesResponse;
import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import com.upheadmanagment.millmitra.dto.request_response.auth.UserDTO;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * DailyGoalResponse Data Transfer Object for DailyGoal entity.
 *
 * @author SUNIT MAL
 * @since 12-12-25
 */
@EqualsAndHashCode(callSuper = true)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DailyGoalResponse extends BaseDTO {

    private UserDTO salesExecutive;
    private RoutesResponse route;
    private BigDecimal targetAmount;
    private LocalDate goalDate;
    private List<DailyGoalProductResponse> products;
}

