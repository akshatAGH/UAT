/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers;

import com.upheadmanagment.millmitra.dto.BrokerDTO;
import com.upheadmanagment.millmitra.dto.CustomerDto;
import com.upheadmanagment.millmitra.dto.GlobalResponse;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.SalesBrokerCustomerAndSegmentationService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/mill-mitra/sales-broker")
public class SalesBrokerController {

    @Autowired
    private SalesBrokerCustomerAndSegmentationService salesBrokerCustomerAndSegmentationService;
    @Autowired
    private MassagesUtil massagesUtil;

    @GetMapping("/get")
    public ResponseEntity<Object> getBroker(@RequestParam(name = "page", defaultValue = "0", required = false) int page,
                                            @RequestParam(name = "size", defaultValue = "0", required = false) int size,
                                            @RequestParam(name = "stateId", required = false) Long stateId) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        if (size == 0)
            response.setData(salesBrokerCustomerAndSegmentationService.getAllBroker(stateId));
        else
            response.setData(salesBrokerCustomerAndSegmentationService.getAllBroker(page, size));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/get-by-id")
    public ResponseEntity<Object> getById(@RequestParam(name = "id") Long id) throws InvalidArgumentException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(salesBrokerCustomerAndSegmentationService.getBrokerById(id));
        return ResponseEntity.ok(response);
    }

    @PostMapping("/create")
    public ResponseEntity<Object> createBroker(@RequestBody @Valid BrokerDTO brokerDTO) throws AppException, EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setData(salesBrokerCustomerAndSegmentationService.createBroker(brokerDTO));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @PutMapping("/update/language-preference/customer")
    public ResponseEntity<Object> updateCustomerLanguagePreference(@RequestBody String whatsappNumber,@RequestBody String languagePreference) throws AppException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(salesBrokerCustomerAndSegmentationService.updatePartyLanguagePreferenceByWhatsappNumber(whatsappNumber,languagePreference));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/delete")
    public ResponseEntity<Object> deleteBroker(@RequestParam(name = "id") Long id) throws AppException, EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(salesBrokerCustomerAndSegmentationService.deleteBroker(id));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    @PutMapping("/update")
    public ResponseEntity<Object> updateBroker(@RequestBody BrokerDTO brokerDTO) throws AppException, EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(salesBrokerCustomerAndSegmentationService.updateBroker(brokerDTO));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    @PutMapping("/add-in-segment")
    public ResponseEntity<Object> addInSegment(@RequestBody BrokerDTO brokerDTO) throws AppException, EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(salesBrokerCustomerAndSegmentationService.addBrokerInSegments(brokerDTO));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }
}
