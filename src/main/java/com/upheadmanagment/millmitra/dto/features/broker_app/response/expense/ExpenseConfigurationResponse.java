/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.features.broker_app.response.expense;

import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import com.upheadmanagment.millmitra.dto.request_response.auth.UserDTO;
import lombok.*;

import java.math.BigDecimal;

/**
 * ExpenseConfigurationResponse DTO for returning expense configuration details
 */
@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ExpenseConfigurationResponse extends BaseDTO {

    private Long userId;
    private String userName;
    private BigDecimal ratePerKm;
    private BigDecimal dailyAllowance;
    private UserDTO user;
}

