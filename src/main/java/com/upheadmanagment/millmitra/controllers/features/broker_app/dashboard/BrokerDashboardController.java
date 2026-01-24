/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.features.broker_app.dashboard;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.dashboard.BrokerDashboardResponse;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.features.broker_app.dashboard.BrokerDashboardService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping(BaseController.BASE_URL_FEATURE + "/dashboard")
@RequiredArgsConstructor
public class BrokerDashboardController {

    private final BrokerDashboardService brokerDashboardService;
    private final MassagesUtil massagesUtil;

    @GetMapping("/get")
    public ResponseEntity<GlobalResponse<BrokerDashboardResponse>> getDashboard(
            @RequestParam(name = "fromDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(name = "toDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) throws AppException, InvalidArgumentException {
        GlobalResponse<BrokerDashboardResponse> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(brokerDashboardService.getDashboard(fromDate, toDate));
        return ResponseEntity.ok(response);
    }
}

