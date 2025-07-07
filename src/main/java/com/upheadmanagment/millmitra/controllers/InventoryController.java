/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.upheadmanagment.millmitra.dto.GlobalResponse;
import com.upheadmanagment.millmitra.dto.InventoryDTO;
import com.upheadmanagment.millmitra.dto.InventoryStockReportDTO;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.InventoryService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@RestController
@RequestMapping("/api/v1/mill-mitra/inventory")
public class InventoryController {

    private static final String successMessage = "global.success.message";
    @Autowired
    private InventoryService inventoryService;
    @Autowired
    private MassagesUtil massagesUtil;

    @PostMapping("/create")
    public ResponseEntity<Object> createInventory(@RequestBody InventoryDTO inventoryDTO) throws JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setData(inventoryService.createInventory(inventoryDTO));
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @PostMapping("/create-batch")
    public ResponseEntity<Object> createInventoryBatch(@RequestBody List<InventoryDTO> inventoryDTO) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setData(inventoryService.createBatchInventory(inventoryDTO));
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping("/all")
    public ResponseEntity<Object> getAllInventory(
            @RequestParam(value = "count", required = false,defaultValue = "0") Integer count,
            @RequestParam(value = "search", required = false) String search
    ) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(inventoryService.getAllInventory(count, search));
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/product/info")
    public ResponseEntity<Object> getProductInfo() throws JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(inventoryService.getProductInfo());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/info")
    public ResponseEntity<Object> getInventoryInfo() throws JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(inventoryService.getInventoryInformation());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/production/info")
    public ResponseEntity<Object> getInventoryInfoForProduction() {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(inventoryService.getInventoryInformationForProduction());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PutMapping("/update")
    public ResponseEntity<Object> updateInventory(
            @RequestBody InventoryDTO inventoryDTO
    ) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(inventoryService.updateInventory(inventoryDTO));
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @DeleteMapping("/delete")
    public ResponseEntity<Object> deleteInventory(@RequestParam Long id) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(inventoryService.deleteInventory(id));
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/get/inventory/stock/report")
    public ResponseEntity<Object> getInventoryStockReport(@RequestParam(value = "date", required = false) LocalDateTime date,
                                                          @RequestParam(value = "from-date", required = false) LocalDateTime fromDate,
                                                          @RequestParam(value = "to-date", required = false) LocalDateTime toDate,
                                                          @RequestParam(value = "productSku", required = false) String productSku) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        if (date != null) {
            fromDate = Objects.requireNonNullElse(date.withHour(0).withMinute(0).withSecond(0), LocalDateTime.now().withHour(0).withMinute(0).withSecond(0));
            toDate = Objects.requireNonNullElse(date.withHour(23).withMinute(59).withSecond(59), LocalDateTime.now().withHour(23).withMinute(59).withSecond(59));
            response.setData(inventoryService.getInventoryStockReport(fromDate, toDate, productSku));
        } else {
            response.setData(inventoryService.getInventoryStockReport(fromDate, toDate, productSku));
        }
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/get/inventory/stock/monthly-report")
    public ResponseEntity<Object> getInventoryStockReport(@RequestParam(value = "from-date", required = false) LocalDate fromDate,
                                                          @RequestParam(value = "to-date", required = false) LocalDate toDate,
                                                          @RequestParam(value = "productSku") String productSku) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(inventoryService.getInventoryMonthlyConsumptionReport(fromDate, toDate, productSku,null));
        response.setMessage(massagesUtil.languageProcess(successMessage));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PutMapping("/update/stock")
    public ResponseEntity<Object> updateInventoryStock(@RequestBody List<InventoryStockReportDTO> inventoryStockReportDTO) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(inventoryService.updateInventoryStockReport(inventoryStockReportDTO));
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

}
