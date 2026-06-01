/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.features.broker_app.other;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.service.features.broker_app.other.CSVReportService;
import com.upheadmanagment.millmitra.telemetry.annotation.TrackFeature;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

/**
 * CSVReportController - Controller for generating CSV reports in Broker App.
 *
 * @author AKSHAT GARG
 * @since 01-06-26
 */
@RestController
@RequestMapping(BaseController.BASE_URL_FEATURE + "/csv-reports")
@RequiredArgsConstructor
public class CSVReportController {

    private final CSVReportService csvReportService;

    /**
     * Generates an expense report CSV for a specific sales person between start and end dates.
     *
     * @param salesPersonId the ID of the sales person
     * @param startDate     the start date for the report (optional, defaults to first day of current month)
     * @param endDate       the end date for the report (optional, defaults to today)
     * @return a ResponseEntity containing the CSV data with appropriate headers
     * @implNote This endpoint generates a CSV report for expenses incurred by a sales person within the specified date range.
     * @apiNote {@code GET /api/v2/mill-mitra/features/csv-reports/expense?salesPersonId={id}&startDate={date}&endDate={date}}
     * @throws EntityNotFoundException if the sales person does not exist
     */
    @GetMapping("/expense")
    @TrackFeature("EXPENSE_REPORT_GENERATE")
    public ResponseEntity<byte[]> generateExpenseReport(
            @RequestParam(name = "salesPersonId") Long salesPersonId,
            @RequestParam(name = "startDate", required = false) LocalDate startDate,
            @RequestParam(name = "endDate", required = false) LocalDate endDate
    ) {
        try {
            byte[] csvData = csvReportService.generateExpenseReport(salesPersonId, startDate, endDate);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.parseMediaType("text/csv"));
            headers.setContentDispositionFormData("attachment", "expense_report_" + salesPersonId + ".csv");

            return ResponseEntity.ok()
                    .headers(headers)
                    .body(csvData);

        } catch (EntityNotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(null);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
        }
    }
}




