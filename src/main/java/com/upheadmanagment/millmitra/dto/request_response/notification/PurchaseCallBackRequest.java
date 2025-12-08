/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.notification;

import com.upheadmanagment.millmitra.enums.global.ResponseStatus;

import java.math.BigDecimal;

public record PurchaseCallBackRequest(
        String bhaavBookId,
        String whatsappNumber,
        String selectedState,
        int trucks,
        ResponseStatus brokerStatus,
        BigDecimal brokerRequestPrice,
        BigDecimal quantity
) {
}
