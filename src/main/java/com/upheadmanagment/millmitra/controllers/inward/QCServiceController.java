/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.inward;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.inward.qc.QCFieldValuesDTO;
import com.upheadmanagment.millmitra.dto.request_response.inward.qc.QualityCheckMarginValuesDTO;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.inward.qc.FormDataService;
import com.upheadmanagment.millmitra.service.inward.qc.QualityCheckService;
import com.upheadmanagment.millmitra.service.other.PdfGeneratorService;
import com.upheadmanagment.millmitra.telemetry.annotation.TrackFeature;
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
@RequestMapping(BaseController.BASE_URL + "/QcService")
public class QCServiceController {

    @Autowired
    private QualityCheckService qualityCheckService;
    @Autowired
    private MassagesUtil massagesUtil;
    @Autowired
    private PdfGeneratorService pdfGeneratorService;
    @Autowired
    private FormDataService formDataService;

    /**
     * Creates a new Quality Check Parameter.
     *
     * @param qualityCheckMarginValuesDTO the DTO containing details for the QC parameter to be created
     * @return ResponseEntity containing a GlobalResponse with the created QC parameter details
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @implNote This endpoint allows the creation of a new Quality Check Parameter in the system.
     * @apiNote {@code POST /api/v1/mill-mitra/QcService/QcParameter/create}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PostMapping("/QcParameter/create")
    public ResponseEntity<Object> createQCParameter(@RequestBody QualityCheckMarginValuesDTO qualityCheckMarginValuesDTO) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(qualityCheckService.createQualityCheckMarginValues(qualityCheckMarginValuesDTO));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /**
     * Updates an existing Quality Check Parameter.
     *
     * @param qualityCheckMarginValuesDTO the DTO containing updated details for the QC parameter
     * @return ResponseEntity containing a GlobalResponse with the updated QC parameter details
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @throws EntityNotFoundException  if the entity is not found
     * @implNote This endpoint allows the update of an existing Quality Check Parameter in the system.
     * @apiNote {@code PUT /api/v1/mill-mitra/QcService/QcParameter/update}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PutMapping("/QcParameter/update")
    public ResponseEntity<Object> updateQCParameter(@RequestBody QualityCheckMarginValuesDTO qualityCheckMarginValuesDTO) throws InvalidArgumentException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(qualityCheckService.editQualityCheckMarginValues(qualityCheckMarginValuesDTO));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves all Quality Check Parameters.
     *
     * @return ResponseEntity containing a GlobalResponse with the list of all QC parameters
     * @throws InvalidArgumentException if an error occurs while fetching the data
     * @implNote This endpoint fetches all Quality Check Parameters from the system.
     * @apiNote {@code GET /api/v1/mill-mitra/QcService/QcParameter/getAll}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/QcParameter/getAll") // TODO: APP USE
    public ResponseEntity<Object> getAllQCParameter() throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(qualityCheckService.getAllQualityCheckMarginValues());
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Saves the quality report answer.
     *
     * @param qcFieldValuesDTO the DTO containing field values for the quality check
     * @return ResponseEntity containing a GlobalResponse with the saved quality report answer
     * @throws EntityNotFoundException  if an entity is not found
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @throws AppException             if an application-specific error occurs
     * @throws JsonProcessingException  if there is an error processing JSON data
     * @implNote This endpoint allows saving the answers for a quality check report.
     * @apiNote {@code POST /api/v1/mill-mitra/QcService/Quality_Check/submit}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @TrackFeature("PURCHASE_QC_REPORT_SUBMISSION")
    @PostMapping("/Quality_Check/submit") // TODO: APP USE
    public ResponseEntity<Object> saveQualityReportAnswer(@RequestBody QCFieldValuesDTO qcFieldValuesDTO) throws EntityNotFoundException, InvalidArgumentException, AppException, JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(qualityCheckService.saveQualityReportAnswer(qcFieldValuesDTO));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /**
     * Retrieves the quality report form.
     *
     * @return ResponseEntity containing a GlobalResponse with the quality report form data
     * @throws EntityNotFoundException  if an entity is not found
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @implNote This endpoint fetches the form data required for the quality check report.
     * @apiNote {@code GET /api/v1/mill-mitra/QcService/Quality_Check/get-form}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/Quality_Check/get-form") // TODO: APP USE
    public ResponseEntity<Object> getQualityReportForm() throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(qualityCheckService.getQCForm());
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Generates a PDF for the quality check report.
     *
     * @param requestId the ID of the request for which the PDF is to be generated
     * @return ResponseEntity containing the PDF as a byte array
     * @throws EntityNotFoundException if an entity is not found
     * @throws AppException            if an application-specific error occurs
     * @implNote This endpoint generates a PDF document based on the quality check report data.
     * @apiNote {@code GET /api/v1/mill-mitra/QcService/Quality_Check/generatePdf?requestId={requestId}}
     * @author SUNIT MAL
     * @since 21-07-25
     */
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

    /**
     * Retrieves a list of shipments for quality check.
     *
     * @param requestDate the date for which the shipment list is requested
     * @return ResponseEntity containing a GlobalResponse with the shipment list
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @implNote This endpoint fetches a list of shipments based on the provided request date.
     * @apiNote {@code GET /api/v1/mill-mitra/QcService/Quality_Check/get-shipment-list?requestDate={requestDate}}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/Quality_Check/get-shipment-list") // TODO: APP USE
    public ResponseEntity<Object> getShipmentList(@RequestParam LocalDateTime requestDate) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(qualityCheckService.getShipmentList(requestDate));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves the quality check report for a specific ID.
     *
     * @param id the ID of the quality check report to retrieve
     * @return ResponseEntity containing a GlobalResponse with the quality check report data
     * @throws InvalidArgumentException if the provided ID is invalid
     * @throws EntityNotFoundException  if no report is found with the given ID
     * @implNote This endpoint fetches the quality check report based on the provided ID.
     * @apiNote {@code GET /api/v1/mill-mitra/QcService/Quality_Check/report?id={id}}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/Quality_Check/report") // TODO: APP USE
    public ResponseEntity<Object> getQualityReport(@RequestParam Long id) throws InvalidArgumentException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(qualityCheckService.getQCResult(id));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Starts the quality check process for a specific shipment and sauda.
     *
     * @param shipmentId the ID of the shipment to start the quality check for
     * @param saudaId    the ID of the sauda to start the quality check for
     * @return ResponseEntity containing a GlobalResponse indicating success
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @implNote This endpoint initiates the quality check process for a specified shipment and sauda.
     * @apiNote {@code GET /api/v1/mill-mitra/QcService/Quality_Check/start?shipmentId={shipmentId}&saudaId={saudaId}}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @TrackFeature("PURCHASE_QC_PROCESS_INITIATION")
    @GetMapping("/Quality_Check/start") // TODO: APP USE
    public ResponseEntity<Object> qcStartAt(@RequestParam Long shipmentId, @RequestParam Long saudaId) throws InvalidArgumentException {
        qualityCheckService.qcStartAt(shipmentId, saudaId);
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(Map.of());
        return new ResponseEntity<>(response, HttpStatus.OK);
    }
}
