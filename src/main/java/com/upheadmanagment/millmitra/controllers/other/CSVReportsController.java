/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.other;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.other.CSVReportsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping(BaseController.BASE_URL + "/csv-reports")
public class CSVReportsController {
    @Autowired
    private CSVReportsService csvReportsService;

    /**
     * Generates and sends a CSV report for inbound details.
     *
     * @param startDate the start date for filtering the report (optional)
     * @param endDate   the end date for filtering the report (optional)
     * @return a ResponseEntity containing the CSV data
     * @implNote This endpoint generates a CSV report for inbound details based on the provided date range.
     * @apiNote {@code GET /api/v1/mill-mitra/csv-reports/inbound-details}
     * @author SUNIT MAL
     * @since 24-10-23
     */
    @GetMapping("/inbound-details")
    public ResponseEntity<byte[]> sendCsvReportInbound(
            @RequestParam(required = false) LocalDateTime startDate,
            @RequestParam(required = false) LocalDateTime endDate
    ) {
        try {
            byte[] csvData = csvReportsService.generateInboundDetailsCSV(startDate, endDate, false, null);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.parseMediaType("text/csv"));
            headers.setContentDispositionFormData("attachment", "inbound_details.csv");

            return ResponseEntity.ok()
                    .headers(headers)
                    .body(csvData);
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
        }
    }

    /**
     * Generates and sends a CSV report for transporter register details.
     *
     * @param startDate the start date for filtering the report (optional)
     * @param endDate   the end date for filtering the report (optional)
     * @return a ResponseEntity containing the CSV data
     * @implNote This endpoint generates a CSV report for transporter register details based on the provided date range.
     * @apiNote {@code GET /api/v1/mill-mitra/csv-reports/transport-details}
     * @author SUNIT MAL
     * @since 24-10-23
     */
    @GetMapping("/transport-details")
    public ResponseEntity<byte[]> sendTransporterRegisterCSV(
            @RequestParam(required = false) LocalDateTime startDate,
            @RequestParam(required = false) LocalDateTime endDate
    ) {
        try {
            byte[] csvData = csvReportsService.generateTransporterRegisterCSV(startDate, endDate, false, null);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.parseMediaType("text/csv"));
            headers.setContentDispositionFormData("attachment", "transporter_register.csv");

            return ResponseEntity.ok()
                    .headers(headers)
                    .body(csvData);
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
        }
    }

    /**
     * Generates and sends a CSV report for dispatch deliveries.
     *
     * @param startDate the start date for filtering the report (optional)
     * @param endDate   the end date for filtering the report (optional)
     * @return a ResponseEntity containing the CSV data
     * @implNote This endpoint generates a CSV report for dispatch deliveries based on the provided date range.
     * @apiNote {@code GET /api/v1/mill-mitra/csv-reports/dispatches}
     * @author SUNIT MAL
     * @since 24-10-23
     */
    @GetMapping("/dispatches")
    public ResponseEntity<byte[]> sendDispatchDeliveriesCSV(
            @RequestParam(required = false) LocalDateTime startDate,
            @RequestParam(required = false) LocalDateTime endDate
    ) {
        try {
            byte[] csvData = csvReportsService.generateDispatchDeliveriesCSV(startDate, endDate, false, null);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.parseMediaType("text/csv"));
            headers.setContentDispositionFormData("attachment", "dispatch_deliveries.csv");

            return ResponseEntity.ok()
                    .headers(headers)
                    .body(csvData);
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
        }
    }

    /**
     * Generates and sends a CSV report for shooting details.
     *
     * @param startDate the start date for filtering the report (optional)
     * @param endDate   the end date for filtering the report (optional)
     * @return a ResponseEntity containing the CSV data
     * @implNote This endpoint generates a CSV report for shooting details based on the provided date range.
     * @apiNote {@code GET /api/v1/mill-mitra/csv-reports/shooting}
     * @author SUNIT MAL
     * @since 24-10-23
     */
    @GetMapping("/shooting")
    public ResponseEntity<byte[]> sendShootingReportCSV(
            @RequestParam(required = false) LocalDateTime startDate,
            @RequestParam(required = false) LocalDateTime endDate,
            @RequestParam(required = false) String shiftId,
            @RequestParam(required = false) String shift
    ) {
        try {
            byte[] csvData = csvReportsService.generateShootingReportCSV(startDate, endDate, false, null, shiftId, shift);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.parseMediaType("text/csv"));
            headers.setContentDispositionFormData("attachment", "shooting_report.csv");

            return ResponseEntity.ok()
                    .headers(headers)
                    .body(csvData);
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
        }
    }

    /**
     * Generates and sends a CSV report for requisition details.
     *
     * @param startDate the start date for filtering the report (optional)
     * @param endDate   the end date for filtering the report (optional)
     * @return a ResponseEntity containing the CSV data
     * @implNote This endpoint generates a CSV report for requisition details based on the provided date range.
     * @apiNote {@code GET /api/v1/mill-mitra/csv-reports/requisition}
     * @author SUNIT MAL
     * @since 24-10-23
     */
    @GetMapping("/requisition")
    public ResponseEntity<byte[]> sendRequisitionReportCSV(
            @RequestParam(required = false) LocalDateTime startDate,
            @RequestParam(required = false) LocalDateTime endDate
    ) {
        try {
            byte[] csvData = csvReportsService.generateRequisitionCSV(startDate, endDate, null);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.parseMediaType("text/csv"));
            headers.setContentDispositionFormData("attachment", "requisition_report.csv");

            return ResponseEntity.ok()
                    .headers(headers)
                    .body(csvData);
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
        }
    }

    /**
     * Generates and sends an Excel report for pending sauda outstanding.
     *
     * @return a ResponseEntity containing the Excel data
     * @apiNote {@code GET /api/v1/mill-mitra/csv-reports/sauda-outstanding-report}
     */
    @GetMapping("/sauda-outstanding-report")
    public ResponseEntity<byte[]> sendSaudaOutstandingReportCSV() {
        try {
            byte[] excelData = csvReportsService.generateSaudaOutStandingReport(null);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
            headers.setContentDispositionFormData("attachment", "sauda_outstanding_report.xlsx");

            return ResponseEntity.ok()
                    .headers(headers)
                    .body(excelData);
        } catch (JsonProcessingException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
        }
    }

    /**
     * Generates and sends a CSV report for pending sauda for sales.
     *
     * @return a ResponseEntity containing the CSV data
     * @implNote This endpoint generates a CSV report for pending sauda for sales.
     * @apiNote {@code GET /api/v1/mill-mitra/csv-reports/sales-sauda-report}
     * @author SUNIT MAL
     * @since 24-10-23
     */
    @GetMapping("/sales-sauda-report")
    public ResponseEntity<byte[]> sendSaudaReport() {
        byte[] csvData = csvReportsService.pendingSaudaReportForSales(null);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("text/csv"));
        headers.setContentDispositionFormData("attachment", "sales_sauda.csv");

        return ResponseEntity.ok()
                .headers(headers)
                .body(csvData);
    }

    /**
     * Generates and sends a CSV report for stock summary.
     *
     * @return a ResponseEntity containing the CSV data
     * @implNote This endpoint generates a CSV report for stock summary.
     * @apiNote {@code GET /api/v1/mill-mitra/csv-reports/stock-summary}
     * @author SUNIT MAL
     * @since 24-10-23
     */
    @GetMapping("/stock-summary")
    public ResponseEntity<byte[]> sendStockSummaryCSV() throws JsonProcessingException {
        byte[] csvData = csvReportsService.generateStockSummary(null);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("text/csv"));
        headers.setContentDispositionFormData("attachment", "stock_summary.csv");

        return ResponseEntity.ok()
                .headers(headers)
                .body(csvData);
    }

    /**
     * Generates and sends a CSV report for monthly consumption.
     *
     * @return a ResponseEntity containing the CSV data
     * @implNote This endpoint generates a CSV report for monthly consumption.
     * @apiNote {@code GET /api/v1/mill-mitra/csv-reports/monthly-consumption}
     * @author SUNIT MAL
     * @since 24-10-23
     */
    @GetMapping("/monthly-consumption")
    public ResponseEntity<Object> sendMonthlyConsumptionCSV() {
        Object csvData = csvReportsService.generateMonthlyConsumptionReport(null);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("text/csv"));
        headers.setContentDispositionFormData("attachment", "monthly_consumption.csv");

        return ResponseEntity.ok()
                .headers(headers)
                .body(csvData);
    }

    /**
     * Generates and sends a CSV report for wheat stock.
     *
     * @return a ResponseEntity containing the CSV data
     * @implNote This endpoint generates a CSV report for wheat stock.
     * @apiNote {@code GET /api/v1/mill-mitra/csv-reports/wheat-stock}
     * @author SUNIT MAL
     * @since 24-10-23
     */
    @GetMapping("/wheat-stock")
    public ResponseEntity<byte[]> sendWheatStockCSV() {
        try {
            byte[] csvData = csvReportsService.generateWheatStockCSV(null);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.parseMediaType("text/csv"));
            headers.setContentDispositionFormData("attachment", "wheat_stock.csv");

            return ResponseEntity.ok()
                    .headers(headers)
                    .body(csvData);
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
        }
    }

    /**
     * Generates and sends a CSV report for wheat stock within a date range.
     *
     * @param fromDate the start date for filtering the report (optional)
     * @param toDate   the end date for filtering the report (optional)
     * @return a ResponseEntity containing the CSV data
     * @implNote This endpoint generates a CSV report for wheat stock based on the provided date range.
     * @apiNote {@code GET /api/v1/mill-mitra/csv-reports/wheat-stock-range}
     * @author SUNIT MAL
     * @since 24-10-23
     */
    @GetMapping("/wheat-stock-range")
    public ResponseEntity<byte[]> sendWheatStockRangeCSV(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) {
        try {
            byte[] csvData = csvReportsService.generateWheatStockCSV(fromDate, toDate);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.parseMediaType("text/csv"));
            headers.setContentDispositionFormData("attachment", "wheat_stock_range.csv");

            return ResponseEntity.ok()
                    .headers(headers)
                    .body(csvData);
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
        }
    }

    /**
     * Generates and sends an Excel report for inward summary.
     *
     * @return a ResponseEntity containing the Excel data
     * @apiNote {@code GET /api/v1/mill-mitra/csv-reports/inward-summary-report}
     */
    @GetMapping("/inward-summary-report")
    public ResponseEntity<byte[]> sendInwardSummaryReportCSV() {
        try {
            byte[] excelData = csvReportsService.generateInwardSummaryReport(null);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
            headers.setContentDispositionFormData("attachment", "inward_summary_report.xlsx");

            return ResponseEntity.ok()
                    .headers(headers)
                    .body(excelData);
        } catch (JsonProcessingException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
        }
    }

    /**
     * Generates and sends a CSV report for inward details.
     *
     * @return a ResponseEntity containing the CSV data
     * @implNote This endpoint generates a CSV report for inward details.
     * @apiNote {@code GET /api/v1/mill-mitra/csv-reports/inward-report}
     * @author SUNIT MAL
     * @since 24-10-23
     */
    @GetMapping("/inward-report")
    public ResponseEntity<byte[]> sendInwardReportCSV() {
        try {
            byte[] csvData = csvReportsService.generateInwardReport();

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.parseMediaType("text/csv"));
            headers.setContentDispositionFormData("attachment", "inward_report.csv");

            return ResponseEntity.ok()
                    .headers(headers)
                    .body(csvData);
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
        }
    }

    /**
     * Generates and sends a CSV report for inward tracking.
     *
     * @return a ResponseEntity containing the CSV data
     * @implNote This endpoint generates a CSV report for inward tracking.
     * @apiNote {@code GET /api/v1/mill-mitra/csv-reports/inward-tracking-report}
     * @author SUNIT MAL
     * @since 24-10-23
     */
    @GetMapping("/inward-tracking-report")
    public ResponseEntity<byte[]> sendInwardTrackingReportCSV() {
        try {
            byte[] csvData = csvReportsService.generateInwardTrackingReport(null);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.parseMediaType("text/csv"));
            headers.setContentDispositionFormData("attachment", "inward_tracking_report.csv");

            return ResponseEntity.ok()
                    .headers(headers)
                    .body(csvData);
        } catch (AppException | InvalidArgumentException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Generates and sends a CSV report for production shift.
     *
     * @return a ResponseEntity containing the CSV data
     * @implNote This endpoint generates a CSV report for production shift.
     * @apiNote {@code GET /api/v1/mill-mitra/csv-reports/shift-report}
     * @author SUNIT MAL
     * @since 24-10-23
     */
    @GetMapping("/shift-report")
    public ResponseEntity<byte[]> sendShiftReportCSV() {
        byte[] csvData = csvReportsService.generateProductionShiftCSVFromDTO(LocalDateTime.now(), 2L);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("text/csv"));
        headers.setContentDispositionFormData("attachment", "shift_report.csv");

        return ResponseEntity.ok()
                .headers(headers)
                .body(csvData);
    }

    /**
     * Generates and downloads the daily inward report Excel file.
     *
     * @param startDate optional report start date
     * @param endDate   optional report end date
     * @param millIds   optional mill IDs; when omitted, all mills are included
     * @return a ResponseEntity containing the Excel file
     * @apiNote {@code GET /api/v1/mill-mitra/csv-reports/daily-inward-report}
     */
    @GetMapping("/daily-inward-report")
    public ResponseEntity<byte[]> sendDailyInwardReportExcel(
            @RequestParam(required = false) LocalDateTime startDate,
            @RequestParam(required = false) LocalDateTime endDate,
            @RequestParam(required = false) List<Long> millIds
    ) {
        try {
            LocalDateTime reportStartDate = startDate != null ? startDate : LocalDate.now().atTime(0, 0, 0);
            LocalDateTime reportEndDate = endDate != null ? endDate : LocalDate.now().atTime(23, 59, 59);
            List<Long> resolvedMillIds = csvReportsService.resolveDailyInwardReportMillIds(millIds);
            byte[] excelData = csvReportsService.generateDailyInwardReportExcel(reportStartDate, reportEndDate, resolvedMillIds);
            String fileName = resolvedMillIds.size() == 1
                    ? csvReportsService.getInwardReportFileName(resolvedMillIds.get(0))
                    : "daily_inward_report.xlsx";

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
            headers.setContentDispositionFormData("attachment", fileName);

            return ResponseEntity.ok()
                    .headers(headers)
                    .body(excelData);
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
        }
    }

}
