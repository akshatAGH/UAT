/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  No part of this code may be reproduced, distributed, or transmitted in any form or by any means, including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers;

import com.upheadmanagment.millmitra.dto.GlobalResponse;
import com.upheadmanagment.millmitra.enums.SaudaStatus;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.ReportingService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/v1/mill-mitra/reporting")
@Tag(name = "Report APIs")
public class ReportController {

    @Autowired
    private ReportingService reportService;
    @Autowired
    private MassagesUtil massagesUtil;

    @GetMapping("/generate")
    public ResponseEntity<Object> generateSaudaReport(
            @RequestParam(value = "startDate", required = true) LocalDateTime startDate,
            @RequestParam(value = "endDate", required = true) LocalDateTime endDate,
            @RequestParam(value = "brokerId", required = true) Long brokerId,
            @RequestParam(value = "saudaStatus", required = true) SaudaStatus saudaStatus

    ) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(reportService.generateGroupedSaudaReport(startDate, endDate, brokerId, saudaStatus));
        return ResponseEntity.ok(response);
    }
}
