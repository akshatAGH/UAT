/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.dashboard;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.service.dashboard.PurchaseService;
import com.upheadmanagment.millmitra.telemetry.annotation.TrackFeature;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalTime;

@RestController
@RequestMapping(BaseController.BASE_URL + "/dashboard/purchase")
@RequiredArgsConstructor
public class PurchaseController {
    private final PurchaseService purchaseService;

    @GetMapping("/get-purchase-dashboard")
    @TrackFeature("DASHBOARD_PURCHASE")
    public ResponseEntity<Object> getPurchaseDashboard(@RequestParam(name = "millId") Long millId,
                                                       @RequestParam(name = "requestDate") LocalDate requestDate,
                                                       @RequestParam(name = "count", required = false, defaultValue = "7") int count,
                                                       @RequestParam(name = "shiftId", required = false) String shiftId) {
        return ResponseEntity.ok(purchaseService.getPurchaseDashboard(millId, requestDate.atTime(LocalTime.now()), count, shiftId));
    }
}
