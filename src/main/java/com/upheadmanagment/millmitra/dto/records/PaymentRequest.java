/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.records;

import com.upheadmanagment.millmitra.annotation.RequireField;

import java.math.BigDecimal;

public record PaymentRequest(
        @RequireField(message = "id is required")
        Long id,
        @RequireField(message = "amount is required")
        BigDecimal amount,
        BigDecimal deductedAmount
) {}
