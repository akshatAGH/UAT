/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.dispatch;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.dispatch.DispatchTruckEntryDTO;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.service.dispatch.DispatchTruckEntryService;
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
@RequestMapping(BaseController.BASE_URL + "/dispatch-truck-entry")
public class DispatchTruckEntryController {

    @Autowired
    private DispatchTruckEntryService dispatchTruckEntryService;

    @Autowired
    private MassagesUtil massagesUtil;

    @TrackFeature("DISPATCH_TRUCK_ENTRY_GENERATE")
    @PostMapping("/create")
    public ResponseEntity<Object> createDispatchTruckEntry(@RequestBody DispatchTruckEntryDTO requestDTO) throws AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        DispatchTruckEntryDTO entryResponse = dispatchTruckEntryService.createDispatchTruckEntry(requestDTO);
        response.setData(entryResponse);
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @PutMapping("/update/{id}")
    public ResponseEntity<Object> updateDispatchTruckEntry(
            @PathVariable Long id,
            @RequestBody DispatchTruckEntryDTO requestDTO) throws EntityNotFoundException, AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        DispatchTruckEntryDTO entryResponse = dispatchTruckEntryService.updateDispatchTruckEntry(id, requestDTO);
        response.setData(entryResponse);
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/get/{id}")
    public ResponseEntity<Object> getDispatchTruckEntryById(@PathVariable Long id) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(dispatchTruckEntryService.getDispatchTruckEntryById(id));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/get")
    public ResponseEntity<Object> getAllDispatchTruckEntries(
            @RequestParam(name = "request-date", required = false) String requestDate,
            @RequestParam(name = "page", defaultValue = "0", required = false) int page,
            @RequestParam(name = "size", defaultValue = "0", required = false) int size) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));

        LocalDate parsedRequestDate = parseRequestDateParam(requestDate);
        if (size == 0) {
            response.setData(dispatchTruckEntryService.getAllDispatchTruckEntries(parsedRequestDate));
        } else {
            response.setData(dispatchTruckEntryService.getAllDispatchTruckEntriesPaginated(page, size, parsedRequestDate));
        }
        return ResponseEntity.ok(response);
    }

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

    @DeleteMapping("/delete/{id}")
    public ResponseEntity<Object> deleteDispatchTruckEntry(@PathVariable Long id) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(dispatchTruckEntryService.deleteDispatchTruckEntry(id));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/search/truck-number")
    public ResponseEntity<Object> searchByTruckNumber(@RequestParam String truckNumber) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(dispatchTruckEntryService.searchByTruckNumber(truckNumber));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/search/challan-number")
    public ResponseEntity<Object> searchByChallanNumber(@RequestParam String challanNumber) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(dispatchTruckEntryService.searchByChallanNumber(challanNumber));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/search/customer")
    public ResponseEntity<Object> searchByCustomer(@RequestParam String customer) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(dispatchTruckEntryService.searchByCustomer(customer));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/search/date-range")
    public ResponseEntity<Object> getDispatchTruckEntriesByDateRange(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(dispatchTruckEntryService.getDispatchTruckEntriesByDateRange(startDate, endDate));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/search/parking-station")
    public ResponseEntity<Object> getDispatchTruckEntriesByParkingStation(@RequestParam String parkingStation) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(dispatchTruckEntryService.getDispatchTruckEntriesByParkingStation(parkingStation));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/mill/get")
    public ResponseEntity<Object> getAllDispatchTruckEntriesByMill(
            @RequestParam(name = "page", defaultValue = "0", required = false) int page,
            @RequestParam(name = "size", defaultValue = "0", required = false) int size) throws JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));

        if (size == 0) {
            response.setData(dispatchTruckEntryService.getAllDispatchTruckEntriesByMill());
        } else {
            response.setData(dispatchTruckEntryService.getAllDispatchTruckEntriesPaginatedByMill(page, size));
        }
        return ResponseEntity.ok(response);
    }

    @GetMapping("/mill/search/truck-number")
    public ResponseEntity<Object> searchByTruckNumberByMill(@RequestParam String truckNumber) throws JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(dispatchTruckEntryService.searchByTruckNumberByMill(truckNumber));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/mill/search/challan-number")
    public ResponseEntity<Object> searchByChallanNumberByMill(@RequestParam String challanNumber) throws JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(dispatchTruckEntryService.searchByChallanNumberByMill(challanNumber));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/mill/search/customer")
    public ResponseEntity<Object> searchByCustomerByMill(@RequestParam String customer) throws JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(dispatchTruckEntryService.searchByCustomerByMill(customer));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/mill/search/date-range")
    public ResponseEntity<Object> getDispatchTruckEntriesByDateRangeByMill(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,
            @RequestParam(name = "page", defaultValue = "0", required = false) int page,
            @RequestParam(name = "size", defaultValue = "0", required = false) int size) throws JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));

        if (size == 0) {
            response.setData(dispatchTruckEntryService.getDispatchTruckEntriesByDateRangeByMill(startDate, endDate));
        } else {
            response.setData(dispatchTruckEntryService.getDispatchTruckEntriesByDateRangePaginatedByMill(startDate, endDate, page, size));
        }
        return ResponseEntity.ok(response);
    }

    @GetMapping("/mill/search/parking-station")
    public ResponseEntity<Object> getDispatchTruckEntriesByParkingStationByMill(@RequestParam String parkingStation) throws JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(dispatchTruckEntryService.getDispatchTruckEntriesByParkingStationByMill(parkingStation));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }
}
