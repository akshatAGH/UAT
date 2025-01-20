/*
 *  Copyright (c) Uphead Management 2025.  All rights reserved.
 *  No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.controllers;

import com.upheadmanagment.millmitra.dto.DeliveryLogDTO;
import com.upheadmanagment.millmitra.dto.DispatchDeliveryDTO;
import com.upheadmanagment.millmitra.dto.GlobalResponse;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.DispatchDeliveryService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;


@Slf4j
@RestController
@RequestMapping("/api/v1/mill-mitra/dispatchDeliveryService")
@Tag(name = "Dispatch Service APIs")
public class DispatchServiceController {

    private static final String successMessage = "global.success.message";
    @Autowired
    private DispatchDeliveryService dispatchDeliveryService;
    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Create DispatchDelivery.
     */
    @PostMapping("/create")
    public ResponseEntity<Object> createDispatchDelivery(@RequestBody @Valid DispatchDeliveryDTO dispatchDeliveryDTO) throws InvalidArgumentException, AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(dispatchDeliveryService.createDispatchDelivery(dispatchDeliveryDTO));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Update DispatchDelivery.
     */
    @PutMapping("/update")
    public ResponseEntity<Object> updateDispatchDelivery(@RequestBody @Valid List<DeliveryLogDTO> deliveryLogDTO, Long dispatchDeliveryId) throws InvalidArgumentException, AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(dispatchDeliveryService.updateDispatchDelivery(deliveryLogDTO, dispatchDeliveryId));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Fetch all DispatchDeliveries.
     */
    @GetMapping("/get")
    public ResponseEntity<Object> getAllDispatchDelivery() throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(dispatchDeliveryService.getAllDispatchDeliveries());
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

}
