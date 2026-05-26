/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.setting;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.inventory.ReportingService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalDateTime;
import org.springframework.format.annotation.DateTimeFormat;

@RestController
@RequestMapping(BaseController.BASE_URL + "/reporting")
public class ReportController {

    @Autowired
    private ReportingService reportService;
    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Generates a grouped sauda report based on the provided date range.
     *
     * @param startDate the start date of the report (optional)
     * @param endDate   the end date of the report (optional)
     * @return ResponseEntity containing a GlobalResponse with the generated report data
     * @throws InvalidArgumentException if an error occurs while generating the report
     * @implNote This endpoint generates a grouped sauda report for the specified date range.
     * @apiNote {@code GET /api/v1/mill-mitra/reporting/generate?startDate={startDate}&endDate={endDate}}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/generate")
    public ResponseEntity<Object> generateSaudaReport(
            @RequestParam(value = "startDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(value = "endDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
    ) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(reportService.generateGroupedSaudaReport(
                startDate != null ? startDate.atStartOfDay() : null,
                endDate != null ? endDate.atTime(23, 59, 59) : null
        ));
        return ResponseEntity.ok(response);
    }
}