/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.contactmanagement;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.service.contactmanagement.BrokerPartyAndSegmentationService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(BaseController.BASE_URL + "/broker-party")
public class BrokerPartyAndSegmentationController {
    @Autowired
    private BrokerPartyAndSegmentationService brokerPartyAndSegmentationService;
    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Retrieves all broker party and segmentation record, optionally filtered by state.
     *
     * @param state the state to filter record by (optional)
     * @return a ResponseEntity containing a GlobalResponse with the list of broker party and segmentation record
     * @implNote This endpoint retrieves all broker party and segmentation record.
     * @apiNote {@code GET /api/v1/mill-mitra/broker-party/get-All-favourite?state={state}}
     * @author SUNIT MAL
     * @since 24-10-23
     */
    @GetMapping("/get-All-favourite")
    public ResponseEntity<Object> getAllFavoriteBrokerPartyAndSegmentation(@RequestParam(name = "state", required = false) String state) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(brokerPartyAndSegmentationService.getAllFavoriteBrokerPartyAndSegmentation(state));
        return ResponseEntity.ok(response);
    }

    /**
     * Retrieves all broker party and segmentation record, optionally filtered by state.
     *
     * @param state the state to filter record by (optional)
     * @return a ResponseEntity containing a GlobalResponse with the list of broker party and segmentation record
     * @implNote This endpoint retrieves all broker party and segmentation record.
     * @apiNote {@code GET /api/v1/mill-mitra/broker-party/get-All?state={state}}
     * @author SUNIT MAL
     * @since 24-10-23
     */
    @GetMapping("/get-All") // TODO: APP USE
    public ResponseEntity<Object> getAllBrokerPartyAndSegmentation(@RequestParam(name = "state", required = false) String state) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(brokerPartyAndSegmentationService.getAllBrokerPartyAndSegmentation(state));
        return ResponseEntity.ok(response);
    }
}
