/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.inward;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.inward.GatePassDTO;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.service.inward.GatePassService;
import com.upheadmanagment.millmitra.telemetry.annotation.TrackFeature;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

@Slf4j
@RestController
@RequestMapping(BaseController.BASE_URL + "/gate-pass")
public class GatePassController {

    @Autowired
    private GatePassService gatePassService;

    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Creates a new gate pass.
     *
     * @param requestDTO the DTO containing details of the gate pass to be created
     * @return ResponseEntity containing a GlobalResponse with the created GatePassDTO details
     * @throws AppException if an application-specific error occurs
     * @implNote This endpoint allows the creation of a new gate pass.
     * @apiNote {@code POST /api/v1/mill-mitra/gate-pass/create}
     */
    @TrackFeature("GATE_PASS_GENARATE")
    @PostMapping("/create")
    public ResponseEntity<Object> createGatePass(@RequestBody GatePassDTO requestDTO) throws AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        GatePassDTO gatePassResponse = gatePassService.createGatePass(requestDTO);
        response.setData(gatePassResponse);
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /**
     * Updates an existing gate pass.
     *
     * @param id         the ID of the gate pass to update
     * @param requestDTO the DTO containing updated details for the gate pass
     * @return ResponseEntity containing a GlobalResponse with the updated GatePassDTO details
     * @throws EntityNotFoundException if no gate pass is found with the given ID
     * @throws AppException            if an application-specific error occurs
     * @implNote This endpoint allows updating an existing gate pass record.
     * @apiNote {@code PUT /api/v1/mill-mitra/gate-pass/update/{id}}
     */
    @PutMapping("/update/{id}")
    public ResponseEntity<Object> updateGatePass(
            @PathVariable Long id,
            @RequestBody GatePassDTO requestDTO) throws EntityNotFoundException, AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        GatePassDTO gatePassResponse = gatePassService.updateGatePass(id, requestDTO);
        response.setData(gatePassResponse);
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    /**
     * Retrieves a gate pass by its ID.
     *
     * @param id the ID of the gate pass to retrieve
     * @return ResponseEntity containing a GlobalResponse with the gate pass details
     * @throws EntityNotFoundException if no gate pass is found with the given ID
     * @implNote This endpoint fetches a gate pass based on the provided ID.
     * @apiNote {@code GET /api/v1/mill-mitra/gate-pass/get/{id}}
     */
    @GetMapping("/get/{id}")
    public ResponseEntity<Object> getGatePassById(@PathVariable Long id) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(gatePassService.getGatePassById(id));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    /**
     * Retrieves all gate passes with optional pagination.
     *
     * @param page the page number to retrieve (default is 0)
     * @param size the number of records per page (default is 0, which means no pagination)
     * @return ResponseEntity containing a GlobalResponse with the list of gate passes
     * @implNote This endpoint fetches all gate passes, optionally paginated.
     * @apiNote {@code GET /api/v1/mill-mitra/gate-pass/get?page={page}&size={size}}
     */
    @GetMapping("/get") // TODO : ADMIN USE
    public ResponseEntity<Object> getAllGatePasses(
            @RequestParam(name = "request-date", required = false) String requestDate,
            @RequestParam(name = "page", defaultValue = "0", required = false) int page,
            @RequestParam(name = "size", defaultValue = "0", required = false) int size) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));

        LocalDate parsedRequestDate = parseRequestDateParam(requestDate);
        if (size == 0) {
            response.setData(gatePassService.getAllGatePasses(parsedRequestDate));
        } else {
            response.setData(gatePassService.getAllGatePassesPaginated(page, size, parsedRequestDate));
        }
        return ResponseEntity.ok(response);
    }

    /**
     * Accepts either a plain date (yyyy-MM-dd) or a date-time string (e.g. yyyy-MM-dd'T'HH:mm:ss.SSS)
     * and normalizes it to a LocalDate for legacy clients.
     */
    private static LocalDate parseRequestDateParam(String requestDate) {
        if (requestDate == null || requestDate.isBlank()) {
            return null;
        }

        String value = requestDate.trim();

        try {
            return LocalDate.parse(value, DateTimeFormatter.ISO_LOCAL_DATE);
        } catch (DateTimeParseException ignored) {
            // try other formats below
        }

        // Common formats seen from clients (without timezone)
        try {
            return LocalDateTime.parse(value, DateTimeFormatter.ISO_LOCAL_DATE_TIME).toLocalDate();
        } catch (DateTimeParseException ignored) {
            // try other formats below
        }

        try {
            return LocalDateTime.parse(value, DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS")).toLocalDate();
        } catch (DateTimeParseException ignored) {
            // try other formats below
        }

        // If timezone/offset is present, parse it and drop time.
        try {
            return OffsetDateTime.parse(value, DateTimeFormatter.ISO_OFFSET_DATE_TIME).toLocalDate();
        } catch (DateTimeParseException ignored) {
            // try other formats below
        }

        try {
            return ZonedDateTime.parse(value, DateTimeFormatter.ISO_ZONED_DATE_TIME).toLocalDate();
        } catch (DateTimeParseException ignored) {
            // fall through
        }

        throw new IllegalArgumentException("Invalid request-date: " + value);
    }

    /**
     * Deletes a gate pass by its ID (soft delete).
     *
     * @param id the ID of the gate pass to delete
     * @return ResponseEntity containing a GlobalResponse with the deletion status
     * @throws EntityNotFoundException if no gate pass is found with the given ID
     * @implNote This endpoint soft deletes a gate pass based on the provided ID.
     * @apiNote {@code DELETE /api/v1/mill-mitra/gate-pass/delete/{id}}
     */
    @DeleteMapping("/delete/{id}") // TODO : ADMIN USE
    public ResponseEntity<Object> deleteGatePass(@PathVariable Long id) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(gatePassService.deleteGatePass(id));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    /**
     * Searches gate passes by truck number.
     *
     * @param truckNumber the truck number to search for
     * @return ResponseEntity containing a GlobalResponse with the matching gate passes
     * @implNote This endpoint searches for gate passes by truck number.
     * @apiNote {@code GET /api/v1/mill-mitra/gate-pass/search/truck-number?truckNumber={truckNumber}}
     */
    @GetMapping("/search/truck-number")
    public ResponseEntity<Object> searchByTruckNumber(@RequestParam String truckNumber) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(gatePassService.searchByTruckNumber(truckNumber));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    /**
     * Searches gate passes by invoice number.
     *
     * @param invoiceNumber the invoice number to search for
     * @return ResponseEntity containing a GlobalResponse with the matching gate passes
     * @implNote This endpoint searches for gate passes by invoice number.
     * @apiNote {@code GET /api/v1/mill-mitra/gate-pass/search/invoice-number?invoiceNumber={invoiceNumber}}
     */
    @GetMapping("/search/invoice-number")
    public ResponseEntity<Object> searchByInvoiceNumber(@RequestParam String invoiceNumber) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(gatePassService.searchByInvoiceNumber(invoiceNumber));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    /**
     * Searches gate passes by supplier name.
     *
     * @param supplier the supplier name to search for
     * @return ResponseEntity containing a GlobalResponse with the matching gate passes
     * @implNote This endpoint searches for gate passes by supplier name.
     * @apiNote {@code GET /api/v1/mill-mitra/gate-pass/search/supplier?supplier={supplier}}
     */
    @GetMapping("/search/supplier")
    public ResponseEntity<Object> searchBySupplier(@RequestParam String supplier) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(gatePassService.searchBySupplier(supplier));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    /**
     * Retrieves gate passes within a date range.
     *
     * @param startDate the start date of the range
     * @param endDate   the end date of the range
     * @return ResponseEntity containing a GlobalResponse with gate passes within the date range
     * @implNote This endpoint fetches gate passes within a specified date range.
     * @apiNote {@code GET /api/v1/mill-mitra/gate-pass/search/date-range?startDate={startDate}&endDate={endDate}}
     */
    @GetMapping("/search/date-range")
    public ResponseEntity<Object> getGatePassesByDateRange(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(gatePassService.getGatePassesByDateRange(startDate, endDate));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    /**
     * Retrieves gate passes by parking station.
     *
     * @param parkingStation the parking station to filter by
     * @return ResponseEntity containing a GlobalResponse with gate passes at the parking station
     * @implNote This endpoint fetches gate passes by parking station.
     * @apiNote {@code GET /api/v1/mill-mitra/gate-pass/search/parking-station?parkingStation={parkingStation}}
     */
    @GetMapping("/search/parking-station")
    public ResponseEntity<Object> getGatePassesByParkingStation(@RequestParam String parkingStation) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(gatePassService.getGatePassesByParkingStation(parkingStation));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    // ==================== Associated Mill IDs Based Endpoints ====================

    /**
     * Retrieves all gate passes for the current user's associated mills with optional pagination.
     *
     * @param page the page number to retrieve (default is 0)
     * @param size the number of records per page (default is 0, which means no pagination)
     * @return ResponseEntity containing a GlobalResponse with the list of gate passes
     * @throws JsonProcessingException if JSON processing fails
     * @implNote This endpoint fetches all gate passes for user's associated mills, optionally paginated.
     * @apiNote {@code GET /api/v1/mill-mitra/gate-pass/mill/get?page={page}&size={size}}
     */
    @GetMapping("/mill/get")
    public ResponseEntity<Object> getAllGatePassesByMill(
            @RequestParam(name = "page", defaultValue = "0", required = false) int page,
            @RequestParam(name = "size", defaultValue = "0", required = false) int size) throws JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));

        if (size == 0) {
            response.setData(gatePassService.getAllGatePassesByMill());
        } else {
            response.setData(gatePassService.getAllGatePassesPaginatedByMill(page, size));
        }
        return ResponseEntity.ok(response);
    }

    /**
     * Searches gate passes by truck number for the current user's associated mills.
     *
     * @param truckNumber the truck number to search for
     * @return ResponseEntity containing a GlobalResponse with the matching gate passes
     * @throws JsonProcessingException if JSON processing fails
     * @implNote This endpoint searches for gate passes by truck number for user's associated mills.
     * @apiNote {@code GET /api/v1/mill-mitra/gate-pass/mill/search/truck-number?truckNumber={truckNumber}}
     */
    @GetMapping("/mill/search/truck-number")
    public ResponseEntity<Object> searchByTruckNumberByMill(@RequestParam String truckNumber) throws JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(gatePassService.searchByTruckNumberByMill(truckNumber));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    /**
     * Searches gate passes by invoice number for the current user's associated mills.
     *
     * @param invoiceNumber the invoice number to search for
     * @return ResponseEntity containing a GlobalResponse with the matching gate passes
     * @throws JsonProcessingException if JSON processing fails
     * @implNote This endpoint searches for gate passes by invoice number for user's associated mills.
     * @apiNote {@code GET /api/v1/mill-mitra/gate-pass/mill/search/invoice-number?invoiceNumber={invoiceNumber}}
     */
    @GetMapping("/mill/search/invoice-number")
    public ResponseEntity<Object> searchByInvoiceNumberByMill(@RequestParam String invoiceNumber) throws JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(gatePassService.searchByInvoiceNumberByMill(invoiceNumber));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    /**
     * Searches gate passes by supplier name for the current user's associated mills.
     *
     * @param supplier the supplier name to search for
     * @return ResponseEntity containing a GlobalResponse with the matching gate passes
     * @throws JsonProcessingException if JSON processing fails
     * @implNote This endpoint searches for gate passes by supplier name for user's associated mills.
     * @apiNote {@code GET /api/v1/mill-mitra/gate-pass/mill/search/supplier?supplier={supplier}}
     */
    @GetMapping("/mill/search/supplier")
    public ResponseEntity<Object> searchBySupplierByMill(@RequestParam String supplier) throws JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(gatePassService.searchBySupplierByMill(supplier));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    /**
     * Retrieves gate passes within a date range for the current user's associated mills.
     *
     * @param startDate the start date of the range
     * @param endDate   the end date of the range
     * @param page      the page number to retrieve (default is 0)
     * @param size      the number of records per page (default is 0, which means no pagination)
     * @return ResponseEntity containing a GlobalResponse with gate passes within the date range
     * @throws JsonProcessingException if JSON processing fails
     * @implNote This endpoint fetches gate passes within a specified date range for user's associated mills.
     * @apiNote {@code GET /api/v1/mill-mitra/gate-pass/mill/search/date-range?startDate={startDate}&endDate={endDate}&page={page}&size={size}}
     */
    @GetMapping("/mill/search/date-range")
    public ResponseEntity<Object> getGatePassesByDateRangeByMill(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,
            @RequestParam(name = "page", defaultValue = "0", required = false) int page,
            @RequestParam(name = "size", defaultValue = "0", required = false) int size) throws JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));

        if (size == 0) {
            response.setData(gatePassService.getGatePassesByDateRangeByMill(startDate, endDate));
        } else {
            response.setData(gatePassService.getGatePassesByDateRangePaginatedByMill(startDate, endDate, page, size));
        }
        return ResponseEntity.ok(response);
    }

    /**
     * Retrieves gate passes by parking station for the current user's associated mills.
     *
     * @param parkingStation the parking station to filter by
     * @return ResponseEntity containing a GlobalResponse with gate passes at the parking station
     * @throws JsonProcessingException if JSON processing fails
     * @implNote This endpoint fetches gate passes by parking station for user's associated mills.
     * @apiNote {@code GET /api/v1/mill-mitra/gate-pass/mill/search/parking-station?parkingStation={parkingStation}}
     */
    @GetMapping("/mill/search/parking-station")
    public ResponseEntity<Object> getGatePassesByParkingStationByMill(@RequestParam String parkingStation) throws JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(gatePassService.getGatePassesByParkingStationByMill(parkingStation));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }
}

