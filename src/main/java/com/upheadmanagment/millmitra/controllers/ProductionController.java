/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.upheadmanagment.millmitra.dto.AdjustmentRequestDTO;
import com.upheadmanagment.millmitra.dto.GlobalResponse;
import com.upheadmanagment.millmitra.dto.ProductionDetailsDTO;
import com.upheadmanagment.millmitra.dto.ReprocessingDTO;
import com.upheadmanagment.millmitra.enums.Shift;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.production.AdjustmentService;
import com.upheadmanagment.millmitra.service.production.ProductionService;
import com.upheadmanagment.millmitra.service.production.SmallPackingService;
import com.upheadmanagment.millmitra.service.purchase.WheatStockService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/v1/mill-mitra/production")
public class ProductionController {
    @Autowired
    private ProductionService productionService;
    @Autowired
    private SmallPackingService smallPackingService;
    @Autowired
    private AdjustmentService adjustmentService;
    @Autowired
    private MassagesUtil massagesUtil;
    @Autowired
    private WheatStockService wheatStockService;

    @GetMapping("/get")
    public ResponseEntity<Object> getProductionShiftInformation(@RequestParam(name = "requestTime") LocalDateTime requestTime,
                                                                @RequestParam(name = "shiftType", required = false) String shift,
                                                                @RequestParam(name = "type", required = false) String type,
                                                                @RequestParam(name = "smallPacking", required = false, defaultValue = "false") boolean smallPacking,
                                                                @RequestParam(name = "chakkiRequest", required = false, defaultValue = "false") boolean chakkiRequest
    ) throws InvalidArgumentException, JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        if (smallPacking) {
            if (shift.equalsIgnoreCase("ALL_DAY")) {
                response.setData(smallPackingService.getTotalSmallPackingReportTable(requestTime, type, false, 0L, null));
            } else {
                response.setData(smallPackingService.getSmallPackingReportTable(requestTime, Shift.valueOf(shift), type, false, 0L, null));
            }
        } else {
            if (shift.equalsIgnoreCase("ALL_DAY")) {
                response.setData(productionService.getTotalShiftReportTable(requestTime, type, false, 0L, null));
            } else {
                response.setData(productionService.getShiftReportTable(requestTime, Shift.valueOf(shift), type, false, 0L, null));
            }
        }

        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/get-production-report")
    public ResponseEntity<Object> getProductionReport(@RequestParam(name = "requestTime") LocalDateTime requestTime,
                                                      @RequestParam(name = "shiftType", required = false) String shift,
                                                      @RequestParam(name = "type", required = false) String type,
                                                      @RequestParam(name = "smallPacking", required = false, defaultValue = "false") boolean smallPacking,
                                                      @RequestParam(name = "millId") Long millId,
                                                      @RequestParam(name = "chakkiRequest", required = false, defaultValue = "false") boolean chakkiRequest
    ) throws InvalidArgumentException, JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        if (smallPacking) {
            if (shift.equalsIgnoreCase("ALL_DAY")) {
                response.setData(smallPackingService.mergeBothShift(smallPackingService.getSmallPackingReportTable(requestTime, Shift.NIGHT_SHIFT, type, true, millId, chakkiRequest),
                        smallPackingService.getSmallPackingReportTable(requestTime, Shift.DAY_SHIFT, type, true, millId, chakkiRequest), requestTime, type, millId, chakkiRequest));
            } else {
                response.setData(smallPackingService.getSmallPackingReportTable(requestTime, Shift.valueOf(shift), type, true, millId, chakkiRequest));
            }
        } else {
            if (shift.equalsIgnoreCase("ALL_DAY")) {
                response.setData(productionService.mergeBothShift(productionService.getShiftReportTable(requestTime, Shift.NIGHT_SHIFT, type, true, millId, chakkiRequest),
                        productionService.getShiftReportTable(requestTime, Shift.DAY_SHIFT, type, true, millId, chakkiRequest), requestTime, type, millId, chakkiRequest));
            } else {
                response.setData(productionService.getShiftReportTable(requestTime, Shift.valueOf(shift), type, true, millId, chakkiRequest));
            }
        }
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/get-chakki-report")
    public ResponseEntity<Object> getChakkiReport(@RequestParam(name = "requestTime") LocalDateTime requestTime,
                                                  @RequestParam(name = "shiftType", required = false) String shift,
                                                  @RequestParam(name = "type", required = false) String type) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        if (shift.equalsIgnoreCase("ALL_DAY")) {
            response.setData(productionService.mergeBothChakkiShift(productionService.getChakkiShiftReportTable(requestTime, Shift.NIGHT_SHIFT, type),
                    productionService.getChakkiShiftReportTable(requestTime, Shift.DAY_SHIFT, type)));
        } else {
            response.setData(productionService.getChakkiShiftReportTable(requestTime, Shift.valueOf(shift), type));
        }
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PutMapping("/update-small-packing")
    public ResponseEntity<Object> updateSmallPacking(@RequestBody @Valid List<ProductionDetailsDTO> productionDetailsDTO) throws InvalidArgumentException, AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(smallPackingService.createSmallPackingDetails(productionDetailsDTO));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }


    @GetMapping("/get/adjustment-field-info")
    public ResponseEntity<Object> getAdjustmentFieldInformation() {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(adjustmentService.getAdjustmentFieldInformation());
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PostMapping("/save/adjustment")
    public ResponseEntity<Object> saveAdjustment(
            @RequestBody AdjustmentRequestDTO adjustmentDTO
    ) throws AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(adjustmentService.createAdjustmentReport(adjustmentDTO));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PostMapping("/update/adjustment")
    public ResponseEntity<Object> updateAdjustment(
            @RequestBody AdjustmentRequestDTO adjustmentDTO
    ) throws AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(adjustmentService.updateAdjustmentReport(adjustmentDTO));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/get-details")
    public ResponseEntity<Object> getProductionDetails() throws AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(productionService.getProductionDetails());
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/get-default-info")
    public ResponseEntity<Object> getDefaultReportDisplayInfo() throws AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(productionService.getDefaultReportDisplayInfo());
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/get-wheat-stock-summary")
    public ResponseEntity<Object> getWheatStockSummary(@RequestParam(name = "requestDate", required = false) LocalDateTime requestDate) throws JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(wheatStockService.getWheatStockSummery(requestDate, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PostMapping("/save")
    public ResponseEntity<Object> saveProductionDetails(
            @RequestBody ProductionDetailsDTO productionDetailsDTO
    ) throws InvalidArgumentException, AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(productionService.createProductionDetails(productionDetailsDTO));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PostMapping("/create-reprocessing")
    public ResponseEntity<Object> createReprocessing(
            @RequestBody ReprocessingDTO reprocessingDTO
    ) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(wheatStockService.createReprocessing(reprocessingDTO));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/get-reprocessing")
    public ResponseEntity<Object> updateReprocessing(
            @RequestParam Long id
    ) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(wheatStockService.getReprocessingById(id));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/get-reprocessing-list")
    public ResponseEntity<Object> getReprocessingList() throws JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(wheatStockService.getReprocessing(LocalDateTime.now(), null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PutMapping("/update-reprocessing")
    public ResponseEntity<Object> updateReprocessing(
            @RequestBody ReprocessingDTO reprocessingDTO
    ) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(wheatStockService.updateReprocessing(reprocessingDTO));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PutMapping("/update")
    public ResponseEntity<Object> updateProductionDetails(@RequestBody @Valid List<ProductionDetailsDTO> productionDetailsList) throws InvalidArgumentException, AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(productionService.insertProductionDetailsForAdmin(productionDetailsList));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

}
