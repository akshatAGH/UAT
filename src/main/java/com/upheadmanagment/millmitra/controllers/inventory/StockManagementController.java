/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.inventory;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.service.inventory.StockManagementService;
import com.upheadmanagment.millmitra.telemetry.annotation.TrackFeature;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * StockManagementController
 * REST API for comprehensive stock management
 *
 * @author SUNIT MAL
 * @since 13-01-26
 */
@Slf4j
@RestController
@RequestMapping(BaseController.BASE_URL + "/stock-management")
public class StockManagementController {

    @Autowired
    private StockManagementService stockManagementService;
    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Get current stock for a specific product
     *
     * @param productBagMappingId the ID of the product
     * @return ResponseEntity containing current stock details
     * @apiNote {@code GET /api/v1/mill-mitra/stock-management/current-stock?productBagMappingId={id}}
     */
    @GetMapping("/current-stock")
    @TrackFeature("INVENTORY_STOCK_ENQUERY")
    public ResponseEntity<Object> getCurrentStock(@RequestParam Long productBagMappingId) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(stockManagementService.getCurrentStock(productBagMappingId));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Get all current stocks for all products
     *
     * @return ResponseEntity containing list of all current stocks
     * @apiNote {@code GET /api/v1/mill-mitra/stock-management/all-current-stocks}
     */
    @GetMapping("/all-current-stocks")
    public ResponseEntity<Object> getAllCurrentStocks() {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(stockManagementService.getAllCurrentStocks());
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/outsource-current-stock")
    public ResponseEntity<Object> getCurrentOutsourceStock(@RequestParam Long outsourceMainProductId) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(stockManagementService.getCurrentOutsourceStock(outsourceMainProductId));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/outsource-all-current-stocks")
    public ResponseEntity<Object> getAllCurrentOutsourceStocks() {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(stockManagementService.getAllCurrentOutsourceStocks());
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/outsource-by-product")
    public ResponseEntity<Object> getOutsourceStockByProduct(@RequestParam Long outsourceMainProductId) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(stockManagementService.getOutsourceStockByProduct(outsourceMainProductId));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Get stock statements by date range
     *
     * @param startDate start date of the range
     * @param endDate   end date of the range
     * @return ResponseEntity containing list of stock statements
     * @apiNote {@code GET /api/v1/mill-mitra/stock-management/by-date-range?startDate={date}&endDate={date}}
     */
    @GetMapping("/by-date-range")
    public ResponseEntity<Object> getStockByDateRange(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(stockManagementService.getStockStatementsByDateRange(startDate, endDate));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Get stock statements for a specific product
     *
     * @param productBagMappingId the ID of the product
     * @return ResponseEntity containing list of stock statements for the product
     * @apiNote {@code GET /api/v1/mill-mitra/stock-management/by-product?productBagMappingId={id}}
     */
    @GetMapping("/by-product")
    public ResponseEntity<Object> getStockByProduct(@RequestParam Long productBagMappingId) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(stockManagementService.getStockStatementsByProduct(productBagMappingId));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Update production quantity
     *
     * @param productBagMappingId the ID of the product
     * @param quantity            the production quantity to add
     * @param dateTime            the date and time of production
     * @return ResponseEntity containing updated stock statement
     * @apiNote {@code POST /api/v1/mill-mitra/stock-management/update-production}
     */
    @PostMapping("/update-production")
    @TrackFeature("PRODUCTION_STOCK_UPDATE")
    public ResponseEntity<Object> updateProduction(
            @RequestParam Long productBagMappingId,
            @RequestParam BigDecimal quantity,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dateTime) {

        if (dateTime == null) {
            dateTime = LocalDateTime.now();
        }

        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(stockManagementService.updateProduction(productBagMappingId, quantity, dateTime));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Update repackaging in (goods received from repackaging)
     *
     * @param productBagMappingId the ID of the product
     * @param quantity            the repackaging in quantity to add
     * @param dateTime            the date and time
     * @return ResponseEntity containing updated stock statement
     * @apiNote {@code POST /api/v1/mill-mitra/stock-management/update-repackaging-in}
     */
    @PostMapping("/update-repackaging-in")
    public ResponseEntity<Object> updateRepackagingIn(
            @RequestParam Long productBagMappingId,
            @RequestParam BigDecimal quantity,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dateTime) {

        if (dateTime == null) {
            dateTime = LocalDateTime.now();
        }

        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(stockManagementService.updateRepackagingIn(productBagMappingId, quantity, dateTime));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Update dispatch/sales quantity
     *
     * @param productBagMappingId the ID of the product
     * @param quantity            the dispatch quantity to add
     * @param dateTime            the date and time
     * @return ResponseEntity containing updated stock statement
     * @apiNote {@code POST /api/v1/mill-mitra/stock-management/update-dispatch}
     */
    @PostMapping("/update-dispatch")
    public ResponseEntity<Object> updateDispatch(
            @RequestParam Long productBagMappingId,
            @RequestParam BigDecimal quantity,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dateTime) {

        if (dateTime == null) {
            dateTime = LocalDateTime.now();
        }

        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(stockManagementService.updateDispatch(productBagMappingId, quantity, dateTime));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Manual stock adjustment (can be positive or negative)
     *
     * @param productBagMappingId the ID of the product
     * @param quantity            the adjustment quantity (positive to add, negative to subtract)
     * @param dateTime            the date and time
     * @return ResponseEntity containing updated stock statement
     * @apiNote {@code POST /api/v1/mill-mitra/stock-management/update-adjustment}
     */
    @PostMapping("/update-adjustment")
    @TrackFeature("ADJUSTMENT_STOCK_UPDATE")
    public ResponseEntity<Object> updateAdjustment(
            @RequestParam Long productBagMappingId,
            @RequestParam BigDecimal quantity,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dateTime) {

        if (dateTime == null) {
            dateTime = LocalDateTime.now();
        }

        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(stockManagementService.updateAdjustment(productBagMappingId, quantity, dateTime));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Recalculate closing stock for all records in a date range
     * Useful for fixing data inconsistencies
     *
     * @param startDate start date of the range
     * @param endDate   end date of the range
     * @return ResponseEntity containing success message
     * @apiNote {@code POST /api/v1/mill-mitra/stock-management/recalculate-closing-stock}
     */
    @PostMapping("/recalculate-closing-stock")
    public ResponseEntity<Object> recalculateClosingStock(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate) {

        stockManagementService.recalculateClosingStock(startDate, endDate);

        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData("Closing stock recalculated successfully for the specified date range");
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }
}
