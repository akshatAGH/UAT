/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.upheadmanagment.millmitra.dto.GlobalResponse;
import com.upheadmanagment.millmitra.dto.QCFieldValuesDTO;
import com.upheadmanagment.millmitra.dto.QualityCheckMarginValuesDTO;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.PdfGeneratorService;
import com.upheadmanagment.millmitra.service.purchase.FormDataService;
import com.upheadmanagment.millmitra.service.purchase.QualityCheckService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/mill-mitra/QcService")
public class QCServiceController {

    @Autowired
    private QualityCheckService qualityCheckService;
    @Autowired
    private MassagesUtil massagesUtil;
    @Autowired
    private PdfGeneratorService pdfGeneratorService;
    @Autowired
    private FormDataService formDataService;


    @PostMapping("/QcParameter/create")
    public ResponseEntity<Object> createQCParameter(@RequestBody QualityCheckMarginValuesDTO qualityCheckMarginValuesDTO) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(qualityCheckService.createQualityCheckMarginValues(qualityCheckMarginValuesDTO));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @PutMapping("/QcParameter/update")
    public ResponseEntity<Object> updateQCParameter(@RequestBody QualityCheckMarginValuesDTO qualityCheckMarginValuesDTO) throws InvalidArgumentException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(qualityCheckService.editQualityCheckMarginValues(qualityCheckMarginValuesDTO));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/QcParameter/getAll")
    public ResponseEntity<Object> getAllQCParameter() throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(qualityCheckService.getAllQualityCheckMarginValues());
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PostMapping("/Quality_Check/submit")
    public ResponseEntity<Object> saveQualityReportAnswer(@RequestBody QCFieldValuesDTO qcFieldValuesDTO) throws EntityNotFoundException, InvalidArgumentException, AppException, JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(qualityCheckService.saveQualityReportAnswer(qcFieldValuesDTO));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping("/Quality_Check/get-form")
    public ResponseEntity<Object> getQualityReportForm() throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(qualityCheckService.getQCForm());
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/Quality_Check/generatePdf")
    public ResponseEntity<byte[]> generatePdf(@RequestParam Long requestId) throws EntityNotFoundException, AppException {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDispositionFormData("filename", "qc.pdf");
        ObjectMapper mapper = new JsonMapper();
        mapper.registerModule(new JavaTimeModule());
        JsonNode jsonNode = mapper.valueToTree(formDataService.getDynamicFormById(requestId));
        return ResponseEntity.ok().headers(headers).body(pdfGeneratorService.convertJsonToPdf(jsonNode));
    }

    @GetMapping("/Quality_Check/get-shipment-list")
    public ResponseEntity<Object> getShipmentList(@RequestParam LocalDateTime requestDate) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(qualityCheckService.getShipmentList(requestDate));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/Quality_Check/report")
    public ResponseEntity<Object> getQualityReport(@RequestParam Long id) throws InvalidArgumentException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(qualityCheckService.getQCResult(id));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/Quality_Check/start")
    public ResponseEntity<Object> qcStartAt(@RequestParam Long shipmentId, @RequestParam Long saudaId) throws InvalidArgumentException {
        qualityCheckService.qcStartAt(shipmentId, saudaId);
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(Map.of());
        return new ResponseEntity<>(response, HttpStatus.OK);
    }
}
