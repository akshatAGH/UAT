/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers;

import com.upheadmanagment.millmitra.dto.GlobalResponse;
import com.upheadmanagment.millmitra.service.purchase.BrokerPartyAndSegmentationService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/mill-mitra/broker-party")
public class BrokerPartyAndSegmentationController {
    @Autowired
    private BrokerPartyAndSegmentationService brokerPartyAndSegmentationService;
    @Autowired
    private MassagesUtil massagesUtil;

    @GetMapping("/get-All-favourite")
    public ResponseEntity<Object> getAllFavoriteBrokerPartyAndSegmentation(@RequestParam(name = "state", required = false) String state) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(brokerPartyAndSegmentationService.getAllFavoriteBrokerPartyAndSegmentation(state));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/get-All")
    public ResponseEntity<Object> getAllBrokerPartyAndSegmentation(@RequestParam(name = "state", required = false) String state) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(brokerPartyAndSegmentationService.getAllBrokerPartyAndSegmentation(state));
        return ResponseEntity.ok(response);
    }
}
