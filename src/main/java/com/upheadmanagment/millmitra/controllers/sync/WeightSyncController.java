/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.sync;

import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.sync.WeightSyncRequest;
import com.upheadmanagment.millmitra.service.sync.WeightSyncService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public (no-auth) controller for receiving weight data from weighbridge machines.
 *
 * <p>Endpoint: {@code POST /api/v1/sync/weight}
 *
 * @author SUNIT MAL
 * @since 11-03-26
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/sync")
public class WeightSyncController {

    private final WeightSyncService weightSyncService;

    /**
     * Receives gross-weight or tare-weight data for a truck and persists it.
     * This endpoint requires no authentication.
     *
     * <pre>
     * Payload examples:
     *   { "truckNumber": "UP34Y7651", "grossWeight": 1352321, "timestamp": "2025-11-20T13:19:40" }
     *   { "truckNumber": "UP34Y7651", "tareWeight":  21321,   "timestamp": "2025-11-20T13:19:40" }
     * </pre>
     *
     * @param request weight sync payload
     * @return {@link GlobalResponse} wrapping the saved record
     */
    @PostMapping("/weight")
    public GlobalResponse<Object> syncWeight(@RequestBody WeightSyncRequest request) {
        return GlobalResponse.of(200, weightSyncService.saveWeightSync(request), "Weight sync saved successfully");
    }
}

