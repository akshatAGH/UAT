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

/**
 * MonthlyGoalRequest Data Transfer Object for MonthlyGoal entity.
 *
 * @author SUNIT MAL
 * @since 12-12-25
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MonthlyGoalRequest {

    private Long id;
    private Long salesExecutiveId;
    private Long partyId;
    private Long productBagMappingId;
    private BigDecimal targetAmount;
    private int monthOfYear;
    private int year;
}
