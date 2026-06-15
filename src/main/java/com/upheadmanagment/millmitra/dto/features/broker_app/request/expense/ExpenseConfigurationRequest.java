/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.features.broker_app.request.expense;

import lombok.*;

import java.math.BigDecimal;

/**
 * ExpenseConfigurationRequest DTO for creating/updating expense configuration
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ExpenseConfigurationRequest {

    private Long id; // for update
    private Long userId;
    private BigDecimal ratePerKm;
    private BigDecimal dailyAllowance;
}

