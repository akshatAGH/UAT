/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.features.broker_app.response.goal_planning;

import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import com.upheadmanagment.millmitra.dto.request_response.auth.UserDTO;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.PartyDto;
import com.upheadmanagment.millmitra.dto.request_response.setting.product.ProductBagMappingDTO;
import lombok.*;

import java.math.BigDecimal;

/**
 * MonthlyGoalResponse Data Transfer Object for MonthlyGoal entity.
 *
 * @author SUNIT MAL
 * @since 12-12-25
 */
@EqualsAndHashCode(callSuper = true)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MonthlyGoalResponse extends BaseDTO {

    private UserDTO salesExecutive;
    private PartyDto party;
    private ProductBagMappingDTO productBagMapping;
    private BigDecimal targetAmount;
    private BigDecimal previousMonthTargetAmount;
    private Integer monthOfYear;
    private Integer year;
}

