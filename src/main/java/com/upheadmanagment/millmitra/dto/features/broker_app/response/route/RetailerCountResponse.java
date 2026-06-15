/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.features.broker_app.response.route;

import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import lombok.*;

/**
 * RetailerCountResponse - Response DTO for retailer count in a specific route and distributor.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RetailerCountResponse{
    private Long routeId;
    private Long customerId;  // distributorId
    private Long retailerCount;
}

