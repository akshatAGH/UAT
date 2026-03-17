/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.dashboard;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.service.dashboard.SalesDashboardService;
import com.upheadmanagment.millmitra.telemetry.annotation.TrackFeature;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping(BaseController.BASE_URL + "/dashboard/sales")
@RequiredArgsConstructor
public class SalesDashboardController {

    private final SalesDashboardService salesDashboardService;

    @GetMapping("/get-sales-dashboard")
    @TrackFeature("DASHBOARD_SALES")
    public ResponseEntity<Object> getSalesDashboard(
            @RequestParam(name = "millId", required = false) Long millId,
            @RequestParam(name = "requestDate", required = false) LocalDate requestDate
    ) {
        return ResponseEntity.ok(salesDashboardService.getSalesDashboard(millId, requestDate));
    }
}

