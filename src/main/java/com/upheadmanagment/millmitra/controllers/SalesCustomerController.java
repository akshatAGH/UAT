/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers;

import com.upheadmanagment.millmitra.dto.CustomerDto;
import com.upheadmanagment.millmitra.dto.GlobalResponse;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.SalesBrokerCustomerAndSegmentationService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/mill-mitra/sales-customer")
@Tag(name = "Sales Customer APIs")
public class SalesCustomerController {

    @Autowired
    private SalesBrokerCustomerAndSegmentationService salesBrokerCustomerAndSegmentationService;
    @Autowired
    private MassagesUtil massagesUtil;

    @GetMapping("/get")
    public ResponseEntity<Object> getCustomer(@RequestParam(name = "page", defaultValue = "0", required = false) int page,
                                            @RequestParam(name = "size", defaultValue = "0", required = false) int size,
                                            @RequestParam(name = "stateId", required = false) Long stateId) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        if (size == 0)
            response.setData(salesBrokerCustomerAndSegmentationService.getAllCustomer(stateId));
        else
            response.setData(salesBrokerCustomerAndSegmentationService.getAllCustomer(page, size));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/get-by-id")
    public ResponseEntity<Object> getById(@RequestParam(name = "id") Long id) throws InvalidArgumentException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(salesBrokerCustomerAndSegmentationService.customerGetById(id));
        return ResponseEntity.ok(response);
    }

    @PostMapping("/create")
    public ResponseEntity<Object> createCustomer(@RequestBody @Valid CustomerDto customerDto) throws AppException, EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setData(salesBrokerCustomerAndSegmentationService.createCustomer(customerDto));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @PutMapping("/update")
    public ResponseEntity<Object> updateCustomer(@RequestBody CustomerDto customerDto) throws AppException, EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(salesBrokerCustomerAndSegmentationService.updateCustomer(customerDto));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/delete")
    public ResponseEntity<Object> deleteCustomer(@RequestParam(name = "id") Long id) throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(salesBrokerCustomerAndSegmentationService.deleteCustomer(id));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    @PutMapping("/add-in-segment")
    public ResponseEntity<Object> addInSegment(@RequestBody CustomerDto customerDto) throws AppException, EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(salesBrokerCustomerAndSegmentationService.addCustomerInSegments(customerDto));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }
}
