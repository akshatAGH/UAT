/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  No part of this code may be reproduced, distributed, or transmitted in any form or by any means, including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers;

import com.upheadmanagment.millmitra.dto.DispatchDeliveryDTO;
import com.upheadmanagment.millmitra.dto.GlobalResponse;
import com.upheadmanagment.millmitra.dto.MinimalDispatchDeliveryDTO;
import com.upheadmanagment.millmitra.enums.DispatchStatus;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.DispatchService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;


@Slf4j
@RestController
@RequestMapping("/api/v1/mill-mitra/dispatch-delivery-service")
@Tag(name = "Dispatch Service APIs")
public class DispatchServiceController {

    @Autowired
    private DispatchService dispatchService;

    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Fetch all DispatchDeliveries created today.
     */
    @GetMapping("/getAll")
    public ResponseEntity<GlobalResponse<List<MinimalDispatchDeliveryDTO>>> getAllDispatchDeliveries() throws InvalidArgumentException {
        GlobalResponse<List<MinimalDispatchDeliveryDTO>> response = new GlobalResponse<>();
        response.setData(dispatchService.getAllDispatchDeliveries());
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Fetch a single DispatchDelivery by ID.
     */
    @GetMapping("/{id}")
    public ResponseEntity<GlobalResponse<DispatchDeliveryDTO>> getDispatchDeliveryById(@PathVariable Long id) {
        GlobalResponse<DispatchDeliveryDTO> response = new GlobalResponse<>();
        response.setData(dispatchService.getDispatchDeliveryById(id));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage("Dispatch Delivery fetched successfully.");
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Create a new DispatchDelivery.
     */
    @PostMapping("/create")
    public ResponseEntity<GlobalResponse<Object>> createDispatchDelivery(@RequestBody DispatchDeliveryDTO dispatchDeliveryDTO) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        dispatchService.createDispatchDelivery(dispatchDeliveryDTO);
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage("Dispatch Delivery created successfully.");
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /**
     * Update an existing DispatchDelivery by ID.
     */
    @PutMapping("/update/{id}")
    public ResponseEntity<GlobalResponse<Object>> updateDispatchDelivery(@PathVariable Long id, @RequestBody DispatchDeliveryDTO dispatchDeliveryDTO) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        dispatchService.updateDispatchDelivery(dispatchDeliveryDTO, id);
        response.setStatus(HttpStatus.OK.value());
        response.setMessage("Dispatch Delivery updated successfully.");
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Change the status of a DispatchDelivery by ID.
     */
    @PatchMapping("/status/{id}")
    public ResponseEntity<GlobalResponse<Object>> changeStatusDispatchDelivery(@PathVariable Long id, @RequestParam DispatchStatus status) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        dispatchService.changeStatusDispatchDelivery(id, status);
        response.setStatus(HttpStatus.OK.value());
        response.setMessage("Dispatch Delivery status updated successfully.");
        return new ResponseEntity<>(response, HttpStatus.OK);
    }
}
