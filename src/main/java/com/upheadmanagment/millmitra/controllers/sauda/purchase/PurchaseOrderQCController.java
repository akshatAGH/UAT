/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.sauda.purchase;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.inward.qc.QCFieldValuesDTO;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.sauda.purchase.qc.PurchaseOrderQualityCheckService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(BaseController.BASE_URL + "/PurchaseOrderQcService")
public class PurchaseOrderQCController {

    @Autowired
    private PurchaseOrderQualityCheckService purchaseOrderQualityCheckService;
    @Autowired
    private MassagesUtil massagesUtil;

    @PostMapping("/Quality_Check/submit")
    public ResponseEntity<Object> saveQualityReportAnswer(@RequestBody QCFieldValuesDTO qcFieldValuesDTO) throws EntityNotFoundException, InvalidArgumentException, AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(purchaseOrderQualityCheckService.saveQualityReportAnswer(qcFieldValuesDTO));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping("/Quality_Check/get-form")
    public ResponseEntity<Object> getQualityReportForm() throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(purchaseOrderQualityCheckService.getQCForm());
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/Quality_Check/report")
    public ResponseEntity<Object> getQCResult(@RequestParam Long id) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(purchaseOrderQualityCheckService.getQCResult(id));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }
}
