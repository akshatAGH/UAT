/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.inventory;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.inventory.InventoryDTO;
import com.upheadmanagment.millmitra.dto.request_response.inventory.InventoryStockReportDTO;
import com.upheadmanagment.millmitra.service.inventory.WheatStockService;
import com.upheadmanagment.millmitra.service.inventory.InventoryService;
import com.upheadmanagment.millmitra.telemetry.annotation.TrackFeature;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@RestController
@RequestMapping(BaseController.BASE_URL + "/inventory")
public class InventoryController {

    private static final String successMessage = "global.success.message";
    @Autowired
    private InventoryService inventoryService;
    @Autowired
    private WheatStockService wheatStockService;
    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Creates a new inventory record.
     *
     * @param inventoryDTO the inventory data transfer object containing details for the inventory to be created
     * @return ResponseEntity containing a GlobalResponse with the created inventory details
     * @throws JsonProcessingException if there is an error processing JSON
     * @implNote This endpoint allows the creation of a new inventory record in the system.
     * @apiNote {@code POST /api/v1/mill-mitra/inventory/create}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PostMapping("/create") // TODO : ADMIN USE
    public ResponseEntity<Object> createInventory(@RequestBody InventoryDTO inventoryDTO) throws JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setData(inventoryService.createInventory(inventoryDTO));
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /**
     * Creates a batch of inventory record.
     *
     * @param inventoryDTO the list of inventory data transfer objects containing details for the inventories to be created
     * @return ResponseEntity containing a GlobalResponse with the created inventories details
     * @implNote This endpoint allows the creation of multiple inventory record in the system.
     * @apiNote {@code POST /api/v1/mill-mitra/inventory/create-batch}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PostMapping("/create-batch") // TODO : ADMIN USE
    public ResponseEntity<Object> createInventoryBatch(@RequestBody List<InventoryDTO> inventoryDTO) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setData(inventoryService.createBatchInventory(inventoryDTO));
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /**
     * Retrieves all inventory record with optional pagination, search and mill filter.
     *
     * @param count  the number of records to retrieve (default 0 = no limit)
     * @param search optional search term
     * @param millId optional mill ID filter; if omitted, stock is summed across the
     *               caller's connected mills (ADMIN sees all mills)
     * @return ResponseEntity containing a GlobalResponse with the list of inventory records
     * @apiNote {@code GET /api/v1/mill-mitra/inventory/all?count={count}&search={search}&millId={millId}}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/all") // TODO : ADMIN USE
    public ResponseEntity<Object> getAllInventory(
            @RequestParam(value = "count",  required = false, defaultValue = "0") int count,
            @RequestParam(value = "search", required = false, defaultValue = "") String search,
            @RequestParam(value = "millId", required = false) Long millId
    ) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(inventoryService.getAllInventory(count, search, millId));
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves product information.
     *
     * @return ResponseEntity containing a GlobalResponse with the product information
     * @throws JsonProcessingException if there is an error processing JSON
     * @implNote This endpoint retrieves general product information.
     * @apiNote {@code GET /api/v1/mill-mitra/inventory/product/info}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/product/info")
    public ResponseEntity<Object> getProductInfo(
            @RequestParam(value = "millId", required = false) Long millId
    ) throws JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(inventoryService.getProductInfo(millId));
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves inventory information.
     *
     * @return ResponseEntity containing a GlobalResponse with the inventory information
     * @throws JsonProcessingException if there is an error processing JSON
     * @implNote This endpoint retrieves general inventory information.
     * @apiNote {@code GET /api/v1/mill-mitra/inventory/info}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/info")
    public ResponseEntity<Object> getInventoryInfo(
            @RequestParam(value = "millId", required = false) Long millId
    ) throws JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(inventoryService.getInventoryInformation(millId));
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves inventory information for production.
     *
     * @return ResponseEntity containing a GlobalResponse with the inventory information for production
     * @implNote This endpoint retrieves inventory information specifically for production purposes.
     * @apiNote {@code GET /api/v1/mill-mitra/inventory/production/info}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/production/info")
    public ResponseEntity<Object> getInventoryInfoForProduction(
            @RequestParam(value = "millId", required = false) Long millId
    ) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(inventoryService.getInventoryInformationForProduction(millId));
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Updates an existing inventory record.
     *
     * @param inventoryDTO the inventory data transfer object containing details for the inventory to be updated
     * @return ResponseEntity containing a GlobalResponse with the updated inventory details
     * @implNote This endpoint allows the update of an existing inventory record in the system.
     * @apiNote {@code PUT /api/v1/mill-mitra/inventory/update}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PutMapping("/update") // TODO : ADMIN USE
    public ResponseEntity<Object> updateInventory(
            @RequestBody InventoryDTO inventoryDTO
    ) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(inventoryService.updateInventory(inventoryDTO));
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Deletes an inventory record by its ID.
     *
     * @param id the ID of the inventory record to be deleted
     * @return ResponseEntity containing a GlobalResponse with the deletion status
     * @implNote This endpoint allows the deletion of an inventory record based on the provided ID.
     * @apiNote {@code DELETE /api/v1/mill-mitra/inventory/delete?id={id}}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @DeleteMapping("/delete") // TODO : ADMIN USE
    public ResponseEntity<Object> deleteInventory(@RequestParam Long id) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(inventoryService.deleteInventory(id));
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves the inventory stock report for a specific date or date range.
     *
     * @param date       the specific date for the report (optional)
     * @param fromDate   the start date of the report (optional)
     * @param toDate     the end date of the report (optional)
     * @param productSku the SKU of the product for which the report is generated
     * @return ResponseEntity containing a GlobalResponse with the inventory stock report details
     * @implNote This endpoint retrieves the inventory stock report for a specific date or date range.
     * @apiNote {@code GET /api/v1/mill-mitra/inventory/get/inventory/stock/report?date={date}&from-date={fromDate}&to-date={toDate}&productSku={productSku}}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/get/inventory/stock/report")
    @TrackFeature("INVENTORY_STOCK_REPORT")
    public ResponseEntity<Object> getInventoryStockReport(@RequestParam(value = "date", required = false) LocalDateTime date,
                                                          @RequestParam(value = "from-date", required = false) LocalDateTime fromDate,
                                                          @RequestParam(value = "to-date", required = false) LocalDateTime toDate,
                                                          @RequestParam(value = "productSku", required = false) String productSku,
                                                          @RequestParam(value = "millIds", required = false) List<Long> millIds) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        if (date != null) {
            fromDate = Objects.requireNonNullElse(date.withHour(0).withMinute(0).withSecond(0), LocalDateTime.now().withHour(0).withMinute(0).withSecond(0));
            toDate = Objects.requireNonNullElse(date.withHour(23).withMinute(59).withSecond(59), LocalDateTime.now().withHour(23).withMinute(59).withSecond(59));
            response.setData(inventoryService.getInventoryStockReport(fromDate, toDate, productSku, millIds));
        } else {
            response.setData(inventoryService.getInventoryStockReport(fromDate, toDate, productSku, millIds));
        }
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves inventory items with per-day stock reports for a date range.
     *
     * @param fromDate start of the report window (optional)
     * @param toDate   end of the report window (optional)
     * @param millIds  mills to include (optional; defaults to caller's mills)
     * @param category optional category filter
     * @param search   optional search term
     * @return list of inventory details with daily {@code stockReport} entries
     * @apiNote {@code GET /api/v1/mill-mitra/inventory/get/inventory/stock/report/detail?from-date={fromDate}&to-date={toDate}&millIds={millIds}&category={category}&search={search}}
     */
    @GetMapping("/get/inventory/stock/report/detail")
    @TrackFeature("INVENTORY_STOCK_REPORT_DETAIL")
    public ResponseEntity<Object> inventoryStockReport(
            @RequestParam(value = "from-date", required = false) LocalDateTime fromDate,
            @RequestParam(value = "to-date", required = false) LocalDateTime toDate,
            @RequestParam(value = "millIds", required = false) List<Long> millIds,
            @RequestParam(value = "category", required = false) String category,
            @RequestParam(value = "search", required = false) String search
    ) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(inventoryService.inventoryStockReport(fromDate, toDate, millIds, category, search));
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves the wheat stock in-stock summary for a date range.
     *
     * @param fromDate the start date of the summary (optional)
     * @param toDate   the end date of the summary (optional)
     * @return ResponseEntity containing the wheat stock range summary
     * @implNote This endpoint is separate from the existing production controller implementation and is used for the
     * in-stock summary report.
     * @apiNote {@code GET /api/v1/mill-mitra/inventory/get/wheat-stock/in-stock-summary?fromDate=2026-04-01&toDate=2026-04-30}
     * @author SUNIT MAL
     * @since 11-05-26
     */
    @GetMapping("/get/wheat-stock/in-stock-summary")
    @TrackFeature("WHEAT_STOCK_RANGE_REPORT")
    public ResponseEntity<Object> getWheatStockInStockSummary(
            @RequestParam(name = "fromDate", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(name = "toDate", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) throws JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        response.setData(wheatStockService.getInStockSummaryByDateRange(fromDate, toDate));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves the inventory stock report for a specific product SKU within a date range.
     *
     * @param fromDate   the start date of the report (optional)
     * @param toDate     the end date of the report (optional)
     * @param productSku the SKU of the product for which the report is generated
     * @return ResponseEntity containing a GlobalResponse with the inventory stock report details
     * @implNote This endpoint retrieves the inventory stock report for a specific product SKU within a given date range.
     * @apiNote {@code GET /api/v1/mill-mitra/inventory/get/inventory/stock/monthly-report?from-date={fromDate}&to-date={toDate}&productSku={productSku}}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/get/inventory/stock/monthly-report")
    public ResponseEntity<Object> getInventoryStockReport(@RequestParam(value = "from-date", required = false) LocalDate fromDate,
                                                          @RequestParam(value = "to-date", required = false) LocalDate toDate,
                                                          @RequestParam(value = "productSku") String productSku,
                                                          @RequestParam(value = "millIds", required = false) List<Long> millIds) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(inventoryService.getInventoryMonthlyConsumptionReport(fromDate, toDate, productSku, millIds));
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves inventory items with monthly consumption reports for a date range.
     *
     * @param fromDate start month (optional)
     * @param toDate   end month (optional)
     * @param millIds  mills to include (optional; defaults to caller's mills)
     * @param category optional category filter
     * @param search   optional search term
     * @return list of inventory details with monthly {@code monthlyReport} entries
     * @apiNote {@code GET /api/v1/mill-mitra/inventory/get/inventory/stock/monthly-report/detail?from-date={fromDate}&to-date={toDate}&millIds={millIds}&category={category}&search={search}}
     */
    @GetMapping("/get/inventory/stock/monthly-report/detail")
    @TrackFeature("INVENTORY_MONTHLY_CONSUMPTION_REPORT_DETAIL")
    public ResponseEntity<Object> inventoryMonthlyConsumptionReport(
            @RequestParam(value = "from-date", required = false) LocalDate fromDate,
            @RequestParam(value = "to-date", required = false) LocalDate toDate,
            @RequestParam(value = "millIds", required = false) List<Long> millIds,
            @RequestParam(value = "category", required = false) String category,
            @RequestParam(value = "search", required = false) String search
    ) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(inventoryService.inventoryMonthlyConsumptionReport(fromDate, toDate, millIds, category, search));
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Updates the inventory stock report.
     *
     * @param inventoryStockReportDTO the list of inventory stock report data transfer objects containing details for the stock report to be updated.
     *                                When {@code id} is null, {@code inventoryId}, {@code millIds}, and {@code createdAt} are required to create a row on that date.
     * @return ResponseEntity containing a GlobalResponse with the updated inventory stock report details
     * @implNote This endpoint allows the update of an existing inventory stock report in the system.
     *           When {@code id} is null, a new daily stock row is created on {@code createdAt} for each {@code millIds} entry and later rows are recascaded.
     * @apiNote {@code PUT /api/v1/mill-mitra/inventory/update/stock}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PutMapping("/update/stock")
    public ResponseEntity<Object> updateInventoryStock(@RequestBody List<InventoryStockReportDTO> inventoryStockReportDTO) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(inventoryService.updateInventoryStockReport(inventoryStockReportDTO));
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/report/stock/update")
    public ResponseEntity<Object> getInventoryStockReport(@RequestParam(value = "count", required = false, defaultValue = "0") int count,
                                                          @RequestParam(value = "search", required = false, defaultValue = "") String search) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(inventoryService.stockUpdateReport(count, search));
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

}
