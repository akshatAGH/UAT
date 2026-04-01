/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.prices;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.prices.DailyWheatPriceDTO;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.prices.DailyWheatPriceService;
import com.upheadmanagment.millmitra.telemetry.annotation.TrackFeature;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping(BaseController.BASE_URL + "/daily-wheat-price")
public class DailyWheatPriceController {

    @Autowired
    private DailyWheatPriceService dailyWheatPriceService;

    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Get wheat price for today.
     * Falls back to latest BhaavBook price if not set.
     */
    @GetMapping("/today")
    public ResponseEntity<Object> getToday(@RequestParam(required = false) Long millId) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(dailyWheatPriceService.getToday(millId));
        return ResponseEntity.ok(response);
    }

    /**
     * Get wheat price for a specific date.
     * Falls back to latest BhaavBook price if not set.
     */
    @GetMapping("/get-by-date")
    public ResponseEntity<Object> getByDate(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Long millId) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(dailyWheatPriceService.getByDate(date, millId));
        return ResponseEntity.ok(response);
    }

    /**
     * Get all wheat prices.
     */
    @GetMapping("/get-all")
    public ResponseEntity<Object> getAll(@RequestParam(required = false) Long millId) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(dailyWheatPriceService.getAll(millId));
        return ResponseEntity.ok(response);
    }

    /**
     * Get wheat prices between date range.
     */
    @GetMapping("/get-by-date-range")
    public ResponseEntity<Object> getByDateRange(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) Long millId) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(dailyWheatPriceService.getByDateRange(startDate, endDate, millId));
        return ResponseEntity.ok(response);
    }

    /**
     * Create or update wheat price for a date.
     */
    @PostMapping("/save")
    public ResponseEntity<Object> save(@RequestBody @Valid DailyWheatPriceDTO dto)
            throws InvalidArgumentException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(dailyWheatPriceService.save(dto));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /**
     * Update wheat price.
     */
    @PutMapping("/update")
    @TrackFeature("DAILY_WHEAT_PRICE_UPDATE")
    public ResponseEntity<Object> update(@RequestBody DailyWheatPriceDTO dto)
            throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(dailyWheatPriceService.update(dto));
        return ResponseEntity.ok(response);
    }

    /**
     * Delete wheat price.
     */
    @DeleteMapping("/delete")
    @TrackFeature("DAILY_WHEAT_PRICE_DELETE")
    public ResponseEntity<Object> delete(@RequestParam Long id) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(dailyWheatPriceService.delete(id));
        return ResponseEntity.ok(response);
    }
}

