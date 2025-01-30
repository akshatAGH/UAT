/*
 *  Copyright (c) Uphead Management 2025.  All rights reserved.
 *  No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.controllers;

import com.upheadmanagment.millmitra.dto.GlobalResponse;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.SalesBrokerCustomerAndSegmentationService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/mill-mitra/sales-broker-party")
@Tag(name = "Broker, Customer And Segmentation Global APIs For Sales")
public class SalesBrokerPartyAndSegmentationController {
    @Autowired
    private SalesBrokerCustomerAndSegmentationService salesBrokerCustomerAndSegmentationService;
    @Autowired
    private MassagesUtil massagesUtil;

    @GetMapping("/get-All-favourite")
    public ResponseEntity<Object> getAllFavoriteBrokerPartyAndSegmentation(@RequestParam(name = "stateId", required = false) Long stateId) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(salesBrokerCustomerAndSegmentationService.getAllFavoriteBrokerCustomerAndSegmentation(stateId));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/get-All")
    public ResponseEntity<Object> getAllBrokerPartyAndSegmentation(@RequestParam(name = "stateId", required = false) Long stateId) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(salesBrokerCustomerAndSegmentationService.getAlleBrokerCustomerAndSegmentation(stateId));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/get-all-product-sauda-response")
    public ResponseEntity<Object> getAllBrokerPartyAndSegmentation() throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(salesBrokerCustomerAndSegmentationService.getAlleBrokerCustomerWithProductSaudaResponse());
        return ResponseEntity.ok(response);
    }
}
