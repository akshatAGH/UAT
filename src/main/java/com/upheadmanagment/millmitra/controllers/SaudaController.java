/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.upheadmanagment.millmitra.annotation.LogApiRequest;
import com.upheadmanagment.millmitra.dto.BhaavBookDTO;
import com.upheadmanagment.millmitra.dto.BhaavResponseDTO;
import com.upheadmanagment.millmitra.dto.GlobalResponse;
import com.upheadmanagment.millmitra.dto.records.PurchaseCallBackRequest;
import com.upheadmanagment.millmitra.enums.ResponseStatus;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.SaudaListActionForPartyAndBroker;
import com.upheadmanagment.millmitra.service.SaudaService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/v1/mill-mitra/sauda")
@Tag(name = "Sauda APIs")
public class SaudaController {
    @Autowired
    private SaudaService saudaService;
    @Autowired
    private MassagesUtil massagesUtil;
    @Autowired
    private SaudaListActionForPartyAndBroker saudaListActionForPartyAndBroker;

    @PostMapping("/create-draft")
    public ResponseEntity<Object> createDraftBhaav(@RequestBody BhaavBookDTO bhaavBookDTO) throws AppException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(saudaService.createDraft(bhaavBookDTO));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @PutMapping("/update-draft")
    public ResponseEntity<Object> updateDraft(@RequestBody BhaavBookDTO bhaavBookDTO) throws AppException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(saudaService.editDraft(bhaavBookDTO));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PostMapping("/draft-process")
    public ResponseEntity<Object> processDraftBhaav(@RequestBody BhaavBookDTO bhaavBookDTO) throws EntityNotFoundException, InvalidArgumentException, AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(saudaService.processBhaav(bhaavBookDTO));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/draft/by-date")
    public ResponseEntity<Object> getAllDraftBhaavByDateBases(@RequestParam(name = "request-date") LocalDateTime requestDate) throws InvalidArgumentException, AppException, JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(saudaService.getAllDraft(requestDate));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/requested-draft/by-date")
    public ResponseEntity<Object> getAllRequestedDraftBhaavByDateBases(@RequestParam(name = "request-date") LocalDateTime requestDate) throws InvalidArgumentException, AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(saudaService.getAllRequestDraft(requestDate));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PostMapping("/create")
    public ResponseEntity<Object> createSauda(@RequestBody BhaavBookDTO bhaavBookDTO) throws AppException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(saudaService.createBhaav(bhaavBookDTO));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping("/get")
    public ResponseEntity<Object> getAllSauda(@RequestParam(defaultValue = "0", required = false) int page,
                                              @RequestParam(defaultValue = "10", required = false) int size) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(saudaService.getAllBhaav(page, size));
        return ResponseEntity.ok(response);
    }


    @GetMapping("/get-by-date")
    public ResponseEntity<Object> getAllByDateBases(@RequestParam(name = "request-date") LocalDateTime requestDate) throws JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(saudaService.getAllBhaavBaseOnDate(requestDate));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PutMapping("/makeBhaavDeactivate")
    public ResponseEntity<Object> makeBhaavDeactivate(@RequestBody BhaavBookDTO bhaavBookDTO) throws InvalidArgumentException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(saudaService.deActiveBhaav(bhaavBookDTO));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

//    @DeleteMapping("/delete/{id}")
//    public ResponseEntity<Object> deleteSauda(@RequestParam(name = "id",required = true) Long id) throws AppException, EntityNotFoundException, InvalidArgumentException {
//        GlobalResponse<Object> response = new GlobalResponse<>();
//        response.setStatus(HttpStatus.OK.value());
//        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
//        response.setData(saudaService.deleteBhaav(id));
//        return new ResponseEntity<>(response, HttpStatus.OK);
//    }

    /* CallBack URL ( WEBHOOK) */
    @PostMapping("/make-a-request")
    @LogApiRequest(type = "PURCHASE_REQUEST_FROM_WHATSAPP")
    public ResponseEntity<Object> makeARequest(@RequestBody PurchaseCallBackRequest bhaavResponseDTO) throws EntityNotFoundException, InvalidArgumentException, JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(saudaService.makeRequest(bhaavResponseDTO));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/get-all-requests")
    public ResponseEntity<Object> getAllRequests(@RequestParam(name = "bhaav-id") Long bhaavId) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(saudaService.getAllRequest(bhaavId));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/get-all-requests-by-date")
    public ResponseEntity<Object> getAllRequestsByDate(@RequestParam(name = "request-date", required = false) LocalDateTime requestDate) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(saudaService.getAllSaudaReport(requestDate));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PostMapping("/executive-response")
    public ResponseEntity<Object> executiveResponse(@RequestBody BhaavResponseDTO bhaavResponseDTO) throws AppException, EntityNotFoundException, InvalidArgumentException, JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(saudaService.purchaseExecutiveProcess(bhaavResponseDTO));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/get-forwarded-requests")
    public ResponseEntity<Object> getForwardedRequests(@RequestParam(name = "request-date") LocalDateTime requestDate) throws InvalidArgumentException, AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(saudaService.getAllForwardRequest(requestDate));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PostMapping("/purchase-head-action")
    public ResponseEntity<Object> purchaseHeadAction(@RequestBody BhaavResponseDTO bhaavResponseDTO) throws AppException, EntityNotFoundException, InvalidArgumentException, JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(saudaService.processForwardRequest(bhaavResponseDTO));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/saudaReport")
    public ResponseEntity<Object> saudaReport(@RequestParam(name = "from-date", required = false) LocalDateTime fromDate,
                                              @RequestParam(name = "to-date", required = false) LocalDateTime toDate) throws AppException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(saudaService.getAllSauda(fromDate, toDate));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/saudaReport/byStatus")
    public ResponseEntity<Object> saudaReport(@RequestParam(name = "request-date", required = false) LocalDateTime fromDate) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(saudaService.getAllSaudaListByStatus(ResponseStatus.COMMIT, fromDate));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PostMapping("/sauda-report/base-on-id")
    public ResponseEntity<Object> saudaReportBaseOnBrokerOrPartyId(@RequestBody BhaavResponseDTO bhaavResponseDTO) throws AppException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(saudaService.getAllSaudaByPartyOrBroker(bhaavResponseDTO));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PostMapping("/sauda-direct-commit")
    public ResponseEntity<Object> saudaDirectCommit(@RequestBody BhaavResponseDTO bhaavResponseDTO) throws AppException, EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(saudaService.requestWithCommit(bhaavResponseDTO));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PostMapping("/standalone-sauda")
    public ResponseEntity<Object> createStandaloneSauda(@RequestBody BhaavResponseDTO bhaavResponseDTO) throws AppException, EntityNotFoundException, InvalidArgumentException, JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(saudaService.createStandaloneSauda(bhaavResponseDTO));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/truck-summary")
    public ResponseEntity<Object> truckSummary(@RequestParam Long bhaavId) throws InvalidArgumentException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(saudaService.collectTargetTruckStatus(bhaavId));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PostMapping("/send-sms")
    public ResponseEntity<Object> sendSMSToUnReceivedUser(@RequestBody BhaavBookDTO bhaavBookDTO) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(saudaService.sendSMSToUnReceivedUser(bhaavBookDTO));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/get-success-sms-count")
    public ResponseEntity<Object> getSuccessSMSCount(@RequestParam(name = "bhaavId") Long bhaavId) throws InvalidArgumentException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(saudaService.collectGetSMSCount(bhaavId));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/get-all-merchant-details")
    public ResponseEntity<Object> getAllMerchantDetails(@RequestParam(name = "bhaavId") Long bhaavId) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(saudaListActionForPartyAndBroker.getPartyAndBrokerListWithAction(bhaavId));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/get-all-merchant-sms-status")
    public ResponseEntity<Object> getAllMerchantDetailsWithSMS(@RequestParam(name = "bhaavId") Long bhaavId, @RequestParam(name = "stateId", required = false) Long stateId) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(saudaListActionForPartyAndBroker.getPartyAndBrokerListWithMassageStatus(bhaavId, stateId));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PutMapping("/cancel-sauda")
    public ResponseEntity<Object> cancelSauda(@RequestParam(name = "requestId") Long requestId) throws InvalidArgumentException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(saudaService.cancelSauda(requestId));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/saudaReportWithoutDate")
    public ResponseEntity<Object> saudaReportWithoutDate() throws AppException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(saudaService.getAllSaudaWithoutDateAndTime());
        return new ResponseEntity<>(response, HttpStatus.OK);
    }
}
