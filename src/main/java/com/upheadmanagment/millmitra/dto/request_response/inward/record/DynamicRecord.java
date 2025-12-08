/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.inward.record;

import com.upheadmanagment.millmitra.enums.global.ResponseStatus;

import java.math.BigDecimal;

public record DynamicRecord(
        String fieldName,
        Object fieldData,
        Long parentId,
        String unitType,
        BigDecimal acceptedValue,
        BigDecimal otherValue,
        ResponseStatus claimStatus,
        boolean claimTrigger
) {
}