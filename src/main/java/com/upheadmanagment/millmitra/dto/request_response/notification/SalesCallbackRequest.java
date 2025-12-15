/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.notification;

import com.upheadmanagment.millmitra.enums.sales.DeliveryType;
import com.upheadmanagment.millmitra.enums.sales.ProductResponse;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record SalesCallbackRequest(
        String whatsappNumber,
        List<products> products,
        String regionName,
        LocalDate expectedDeliveryDate,
        ProductResponse supplierStatus,
        DeliveryType deliveryType
) {
    public record products(
            Long id,
            BigDecimal price,
            BigDecimal quantity
    ) {
    }

}
