/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers;

import com.upheadmanagment.millmitra.dto.GlobalResponse;
import com.upheadmanagment.millmitra.dto.BrokerDTO;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.BrokerPartyAndSegemntationService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/mill-mitra/broker")
@Tag(name = "Broker APIs")
public class BrokerController {

    @Autowired
    private BrokerPartyAndSegemntationService brokerPartyAndSegemntationService;
    @Autowired
    private MassagesUtil massagesUtil;

    @GetMapping("/get")
    public ResponseEntity<Object> getBroker(@RequestParam(defaultValue = "0", required = false) int page,
                                            @RequestParam(defaultValue = "10", required = false) int size) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(brokerPartyAndSegemntationService.getAllBroker(page, size));
        return ResponseEntity.ok(response);
    }

    @PostMapping("/create")
    public ResponseEntity<Object> createBroker(@RequestBody @Valid BrokerDTO brokerDTO) throws AppException, EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setData(brokerPartyAndSegemntationService.createBroker(brokerDTO));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @PutMapping("/update")
    public ResponseEntity<Object> updateBroker(@RequestBody @Valid BrokerDTO brokerDTO) throws AppException, EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(brokerPartyAndSegemntationService.updateBroker(brokerDTO));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/get-favourite-broker")
    public ResponseEntity<Object> getAllFavouriteBroker(@RequestParam(name = "bhaavId", required = false) Long bhaavId, @RequestParam(name = "isFavourite", required = false, defaultValue = "false") boolean isFavourite) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(brokerPartyAndSegemntationService.getAllFavouriteBrokerWithAllowActions(bhaavId, isFavourite));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }
}
