/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.tally;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.tally.BrokerCodeDTO;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.tally.BrokerCodeService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(BaseController.BASE_URL + "/broker-code")
public class BrokerCodeController {

    private static final String successMessage = "global.success.message";

    @Autowired
    private BrokerCodeService brokerCodeService;

    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Create or update BrokerCodes.
     *
     * @param brokerCodeDTOs the list of DTOs containing broker code details
     * @return ResponseEntity containing a GlobalResponse with the created/updated BrokerCodeDTOs
     * @implNote No authentication required for this endpoint.
     * @apiNote {@code POST /api/v1/mill-mitra/broker-code/create-or-update}
     */
    @PostMapping("/create-or-update")
    public ResponseEntity<Object> createOrUpdateBrokerCodes(@RequestBody List<BrokerCodeDTO> brokerCodeDTOs) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(brokerCodeService.createOrUpdateBrokerCodes(brokerCodeDTOs));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Get all BrokerCodes.
     *
     * @return ResponseEntity containing a GlobalResponse with the list of all broker codes
     * @implNote No authentication required for this endpoint.
     * @apiNote {@code GET /api/v1/mill-mitra/broker-code/get}
     */
    @GetMapping("/get")
    public ResponseEntity<Object> getAllBrokerCodes() {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(brokerCodeService.getAllBrokerCodes());
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Delete BrokerCode by ID.
     *
     * @param id the ID of the broker code to be deleted
     * @return ResponseEntity containing a GlobalResponse with the deleted BrokerCodeDTO
     * @apiNote {@code DELETE /api/v1/mill-mitra/broker-code/delete}
     * @throws InvalidArgumentException if the provided ID is invalid
     * @throws EntityNotFoundException  if no broker code is found for the given ID
     */
    @DeleteMapping("/delete")
    public ResponseEntity<Object> deleteBrokerCode(@Valid @RequestParam(name = "id") Long id)
            throws InvalidArgumentException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(brokerCodeService.deleteBrokerCode(id));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }
}
