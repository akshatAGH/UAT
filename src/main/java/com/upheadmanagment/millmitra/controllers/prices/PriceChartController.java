/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.prices;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.prices.PriceChartCreateRequest;
import com.upheadmanagment.millmitra.dto.request_response.prices.PriceChartUpdateRequest;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.prices.PriceChartService;
import com.upheadmanagment.millmitra.telemetry.annotation.TrackFeature;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping(BaseController.BASE_URL + "/price-chart")
public class PriceChartController {

    @Autowired
    private PriceChartService priceChartService;
    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Get all price charts.
     *
     * @param millId optional filter to get price charts by mill ID (from ExMill table)
     */
    @GetMapping("/get-all")
    public ResponseEntity<Object> getAll(@RequestParam(required = false) Long millId) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(priceChartService.getAll(millId));
        return ResponseEntity.ok(response);
    }

    /**
     * Get price chart by ID.
     */
    @GetMapping("/get-by-id")
    public ResponseEntity<Object> getById(@RequestParam Long id) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(priceChartService.getById(id));
        return ResponseEntity.ok(response);
    }

    /**
     * Get price charts by date.
     *
     * @param date   the date to filter price charts
     * @param millId optional filter to get price charts by mill ID (from ExMill table)
     */
    @GetMapping("/get-by-date")
    public ResponseEntity<Object> getByDate(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Long millId) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(priceChartService.getByDate(date, millId));
        return ResponseEntity.ok(response);
    }

    /**
     * Get price charts between date range.
     *
     * @param startDate the start date of the range
     * @param endDate   the end date of the range
     * @param millId    optional filter to get price charts by mill ID (from ExMill table)
     */
    @GetMapping("/get-by-date-range")
    public ResponseEntity<Object> getByDateRange(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) Long millId) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(priceChartService.getByDateRange(startDate, endDate, millId));
        return ResponseEntity.ok(response);
    }

    /**
     * Create a new price chart from ExMill price IDs.
     * Request body should contain:
     * - chartDate (optional, defaults to today)
     * - chartName (optional)
     * - exMillPriceIds (required): list of ExMill price IDs to include
     */
    @PostMapping("/create")
    public ResponseEntity<Object> create(@RequestBody @Valid PriceChartCreateRequest request)
            throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(priceChartService.create(request));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /**
     * Update price chart (mainly for MRP modifications).
     * Request body should contain:
     * - id (required): price chart ID
     * - chartName (optional): new chart name
     * - itemUpdates (optional): list of item updates with itemId and mrpPerUnit
     */
    @PutMapping("/update")
    @TrackFeature("PRICE_CHART_UPDATE")
    public ResponseEntity<Object> update(@RequestBody PriceChartUpdateRequest request)
            throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(priceChartService.update(request));
        return ResponseEntity.ok(response);
    }

    /**
     * Add more ExMill prices to an existing price chart.
     */
    @PostMapping("/add-items")
    public ResponseEntity<Object> addItems(
            @RequestParam Long chartId,
            @RequestBody List<Long> exMillPriceIds) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(priceChartService.addItemsToChart(chartId, exMillPriceIds));
        return ResponseEntity.ok(response);
    }

    /**
     * Remove an item from price chart.
     */
    @DeleteMapping("/remove-item")
    public ResponseEntity<Object> removeItem(
            @RequestParam Long chartId,
            @RequestParam Long itemId) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(priceChartService.removeItemFromChart(chartId, itemId));
        return ResponseEntity.ok(response);
    }

    /**
     * Delete a price chart (soft delete).
     */
    @DeleteMapping("/delete")
    @TrackFeature("PRICE_CHART_DELETE")
    public ResponseEntity<Object> delete(@RequestParam Long id) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(priceChartService.delete(id));
        return ResponseEntity.ok(response);
    }
}

