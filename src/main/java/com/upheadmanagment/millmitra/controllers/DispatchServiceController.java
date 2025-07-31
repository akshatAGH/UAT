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
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.sale.DispatchDeliveryService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;


@Slf4j
@RestController
@RequestMapping("/api/v1/mill-mitra/dispatchDeliveryService")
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
    public ResponseEntity<Object> createDispatchDelivery(@RequestBody DispatchDeliveryDTO dispatchDeliveryDTO) throws InvalidArgumentException, AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(dispatchDeliveryService.createDispatchDelivery(dispatchDeliveryDTO));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Fetch all DispatchDeliveries.
     */
    @GetMapping("/get-dispatch-report")
    public ResponseEntity<Object> getAllDispatchDelivery(
            @RequestParam(value = "date", required = false) LocalDateTime date
    ) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(dispatchDeliveryService.getAllDispatchDeliveriesByDate(date, null));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/get")
    public ResponseEntity<Object> getAllDispatchDeliveryByMill(
    ) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(dispatchDeliveryService.getAllDispatchDeliveriesFilteredMIll());
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Fetch all DispatchDeliveries by date.
     */
    @GetMapping("/getByDate")
    public ResponseEntity<Object> getAllDispatchDeliveryByDate(
            @RequestParam(value = "date", required = false) LocalDateTime date,
            @RequestParam(value = "from-date", required = false) LocalDateTime fromDate,
            @RequestParam(value = "to-date", required = false) LocalDateTime toDate
    ) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        if (Objects.nonNull(date)) {
            response.setData(dispatchDeliveryService.getAllDispatchDeliveriesByDate(date, null));
        } else {
            response.setData(dispatchDeliveryService.getAllDispatchDeliveriesByDate(fromDate, toDate, false, null));
        }
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Fetch DispatchDelivery by id.
     */
    @GetMapping("/get/{id}")
    public ResponseEntity<Object> getDispatchDeliveryById(@PathVariable Long id) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(dispatchDeliveryService.getDispatchDeliveryById(id));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Update Dispatch information. Those are basically kathaWeight and billWeight.
     *
     * @param dispatchDeliveryDTO where required fields are id, billWeight, kathaWeight.
     * @return ResponseEntity with status success and updated DispatchDeliveryDTO
     * @throws EntityNotFoundException when requested dispatch record is not found
     */
    @PutMapping("/update")
    public ResponseEntity<Object> updateDispatchDelivery(@RequestBody DispatchDeliveryDTO dispatchDeliveryDTO) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(dispatchDeliveryService.updateDispatchReport(dispatchDeliveryDTO));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PutMapping("/batch-update")
    public ResponseEntity<Object> batchUpdateDispatchDelivery(@RequestBody List<DispatchDeliveryDTO> dispatchDeliveryDTOs) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(dispatchDeliveryService.batchUpdateDispatchReport(dispatchDeliveryDTOs));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PutMapping("/information-update")
    public ResponseEntity<Object> batchUpdateDispatchDeliveryByMill(@RequestBody DeliveryLogDTO deliveryLogDTO) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(dispatchDeliveryService.dispatchUpdate(deliveryLogDTO));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }
}
