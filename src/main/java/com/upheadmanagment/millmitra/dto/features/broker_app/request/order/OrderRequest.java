/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.features.broker_app.request.order;

import com.upheadmanagment.millmitra.enums.features.OrderStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
public class OrderRequest {
    private Long id;
    private LocalDate orderDate;
    private BigDecimal orderValue;
    private OrderStatus orderStatus;
    private Long distributorId;
    private Long retailerId;
    private Long visitId;
    private List<ProductWiseInfoRequest> productWiseDetails;
}