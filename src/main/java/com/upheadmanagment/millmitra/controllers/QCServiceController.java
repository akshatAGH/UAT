/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers;

import com.upheadmanagment.millmitra.dto.GlobalResponse;
import com.upheadmanagment.millmitra.dto.QCFieldValuesDTO;
import com.upheadmanagment.millmitra.dto.QualityCheckMarginValuesDTO;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.QCService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/mill-mitra/QcService")
public class QCServiceController {

    @Autowired
    private QCService qcService;
    @Autowired
    private MassagesUtil massagesUtil;


    @PostMapping("/QcParameter/create")
    public ResponseEntity<Object> createQCParameter(@RequestBody QualityCheckMarginValuesDTO qualityCheckMarginValuesDTO) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(qcService.createQualityCheckMarginValues(qualityCheckMarginValuesDTO));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping("/QcParameter/getAll")
    public ResponseEntity<Object> getAllQCParameter() throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(qcService.getAllQualityCheckMarginValues());
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @PostMapping("/Quality_Check/submit")
    public ResponseEntity<Object> saveQualityReportAnswer(@RequestBody QCFieldValuesDTO qcFieldValuesDTO) throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(qcService.saveQualityReportAnswer(qcFieldValuesDTO));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }
}
