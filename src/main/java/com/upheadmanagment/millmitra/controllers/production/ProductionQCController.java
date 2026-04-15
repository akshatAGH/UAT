/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.production;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.inward.qc.QCFieldValuesDTO;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.production.qc.ProductionQualityCheckService;
import com.upheadmanagment.millmitra.telemetry.annotation.TrackFeature;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.LocalTime;

@RestController
@RequestMapping(BaseController.V2_BASE_URL + "/ProductionQcService")
public class ProductionQCController {

    @Autowired
    private ProductionQualityCheckService productionQualityCheckService;
    @Autowired
    private MassagesUtil massagesUtil;

    @PostMapping("/Quality_Check/submit") // TODO: APP USE
    @TrackFeature("PRODUCTION_QC_SUBMIT")
    public ResponseEntity<Object> saveQualityReportAnswer(@RequestBody QCFieldValuesDTO qcFieldValuesDTO) throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(productionQualityCheckService.saveQualityReportAnswer(qcFieldValuesDTO));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping("/Quality_Check/get-form") // TODO: APP USE
    public ResponseEntity<Object> getQualityReportForm() throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(productionQualityCheckService.getQCForm());
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/Quality_Check/report") // TODO: APP USE
    public ResponseEntity<Object> getQCResult(@RequestParam Long id) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(productionQualityCheckService.getQCResult(id));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/Quality_Check/get-all-reports")
    public ResponseEntity<Object> getAllQCReports(
            @RequestParam(name = "fromDate", required = false) LocalDateTime fromDate,
            @RequestParam(name = "toDate", required = false) LocalDateTime toDate,
            @RequestParam(name = "count", required = false, defaultValue = "0") int count
    ) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(productionQualityCheckService.getAllQCReports(
                fromDate != null ? fromDate.withHour(0).withMinute(0).withSecond(0) : LocalDateTime.now().with(LocalTime.MIN),
                toDate != null ? toDate.withHour(23).withMinute(59).withSecond(59) : LocalDateTime.now().with(LocalTime.MAX),
                count
        ));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/Quality_Check/get-by-reference-id")
    public ResponseEntity<Object> getQCReportByReferenceId(@RequestParam Long referenceId,
                                                           @RequestParam(required = false) String shiftId,
                                                           @RequestParam(required = false) java.util.List<Long> productBagMappingIds) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(productionQualityCheckService.getQCReportByReferenceId(referenceId, shiftId, productBagMappingIds));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }
}
