/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.upheadmanagment.millmitra.dto.ClaimInformation;
import com.upheadmanagment.millmitra.dto.GlobalResponse;
import com.upheadmanagment.millmitra.dto.InboundResponseDTO;
import com.upheadmanagment.millmitra.dto.InboundingDTO;
import com.upheadmanagment.millmitra.dto.records.InboundUpdateRequest;
import com.upheadmanagment.millmitra.dto.records.PaymentRequest;
import com.upheadmanagment.millmitra.enums.ResponseStatus;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.service.purchase.InboundService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/v1/mill-mitra/inbounding")
public class InboundController {
    @Autowired
    private InboundService inboundService;
    @Autowired
    private MassagesUtil massagesUtil;

    @PostMapping("/create")
    public ResponseEntity<Object> saveInboundDetails(@RequestBody InboundingDTO requestDTO) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(inboundService.saveProductDetails(requestDTO));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping("/get")
    public ResponseEntity<Object> getInboundDetails() throws JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(inboundService.getALlInboundDetails());
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/get/{id}")
    public ResponseEntity<Object> getInboundDetailsById(@PathVariable Long id) throws EntityNotFoundException, JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(inboundService.getInboundDetails(id));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PutMapping("/update")
    public ResponseEntity<Object> updateInboundDetails(@RequestBody InboundUpdateRequest requestDTO) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(inboundService.updateInboundDetails(requestDTO));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/getInboundDetailsByDate")
    public ResponseEntity<Object> getAllInboundDetailsByDate(@RequestParam(name = "request-date") LocalDateTime requestDate) throws JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        List<InboundResponseDTO> inboundResponseDTOs = inboundService.getInboundDetailsByDate(requestDate);
        response.setData(inboundResponseDTOs);
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/get-inward-summary")
    public ResponseEntity<Object> getInwardSummery(@RequestParam(name = "date", required = false) LocalDateTime date,
                                                   @RequestParam(name = "from-date", required = false) LocalDateTime fromDate,
                                                   @RequestParam(name = "to-date", required = false) LocalDateTime toDate) throws JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        if (date != null) {
            fromDate = date.withHour(0).withMinute(0).withSecond(0);
            toDate = date.withHour(23).withMinute(59).withSecond(59);
            response.setData(inboundService.getInwardSummery(fromDate, toDate, null));
        } else {
            response.setData(inboundService.getInwardSummery(fromDate, toDate, null));
        }
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/get-inbound-details")
    public ResponseEntity<Object> getAllInboundDetails(@RequestParam(name = "request-date") LocalDateTime requestDate) throws JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(inboundService.getInboundDetailsByDateInList(requestDate));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/get-inbound-summery")
    public ResponseEntity<Object> getAllInboundDetailsSummery(@RequestParam(name = "request-date") LocalDateTime requestDate) throws JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(inboundService.getInboundDetailsSummery(requestDate));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Get all inbound details without mill information.
     *
     * @param fromDate the date from which to retrieve inbound details
     * @return ResponseEntity containing the status, message, and list of inbound details
     * @throws JsonProcessingException if there is an error processing JSON data
     * @apiNote {@code GET /api/v1/mill-mitra/inbounding/getInboundDetailsWithoutMill?requestDate={requestDate}}
     */
    @GetMapping("/getInboundDetailsWithoutMill")
    public ResponseEntity<Object> getAllInboundDetailsWithoutMill(@RequestParam(name = "requestDate", required = false) LocalDateTime fromDate) throws JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        List<InboundResponseDTO> inboundResponseDTOs = inboundService.getInboundDetailsByDate(fromDate);
        response.setData(inboundResponseDTOs);
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Update the payment status of an inbound request.
     *
     * @param paymentRequest the payment request containing the details of the payment
     * @return ResponseEntity with the status and message of the operation
     * @throws EntityNotFoundException if the inbound request is not found
     * @apiNote {@code PUT /api/v1/mill-mitra/inbounding/payment-complete}
     * @author SUNIT MAL
     * @since 24-07-25
     */
    @PutMapping("/payment-complete")
    public ResponseEntity<Object> updatePaymentStatus(@RequestBody PaymentRequest paymentRequest) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(inboundService.paymentComplete(paymentRequest));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/get-claim-information")
    public ResponseEntity<Object> getClaimInformation(@RequestParam(name = "inboundId") Long inboundId) throws EntityNotFoundException, JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(inboundService.getClaimInformation(inboundId));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PutMapping("/update-claim-information")
    public ResponseEntity<Object> updateClaimInformation(@RequestBody ClaimInformation claimInformation,
                                                         @RequestParam(name = "inboundId") Long inboundId,
                                                         @RequestParam(name = "requestType") ResponseStatus requestStatus) {
        inboundService.updateClaimInformation(claimInformation, inboundId, requestStatus);
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData("Claim information updated successfully");
        return new ResponseEntity<>(response, HttpStatus.OK);
    }


}
