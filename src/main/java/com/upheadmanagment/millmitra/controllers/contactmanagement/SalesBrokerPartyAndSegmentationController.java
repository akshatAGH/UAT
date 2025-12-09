/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.contactmanagement;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.contactmanagement.SalesBrokerCustomerAndSegmentationService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(BaseController.BASE_URL + "/sales-broker-party")
public class SalesBrokerPartyAndSegmentationController {
    @Autowired
    private SalesBrokerCustomerAndSegmentationService salesBrokerCustomerAndSegmentationService;
    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Retrieves all favorite broker party and segmentation information.
     *
     * @param state the state to filter the results (optional)
     * @return ResponseEntity containing a GlobalResponse with the list of favorite broker party and segmentation
     * @implNote This endpoint fetches all favorite broker party and segmentation information, optionally filtered by state.
     * @apiNote {@code GET /api/v1/mill-mitra/sales-broker-party/get-All-favourite?state={state}}
     * @author SUNIT MAL
     * @since 21-07-25
     * @throws InvalidArgumentException if an error occurs while fetching the data
     */
    @GetMapping("/get-All-favourite")
    public ResponseEntity<Object> getAllFavoriteBrokerPartyAndSegmentation(@RequestParam(name = "state", required = false) String state) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(salesBrokerCustomerAndSegmentationService.getAllFavoriteBrokerCustomerAndSegmentation(state));
        return ResponseEntity.ok(response);
    }

    /**
     * Retrieves all broker party and segmentation information.
     *
     * @param state the state to filter the results (optional)
     * @return ResponseEntity containing a GlobalResponse with the list of all broker party and segmentation
     * @implNote This endpoint fetches all broker party and segmentation information, optionally filtered by state.
     * @apiNote {@code GET /api/v1/mill-mitra/sales-broker-party/get-All?state={state}}
     * @author SUNIT MAL
     * @since 21-07-25
     * @throws InvalidArgumentException if an error occurs while fetching the data
     */
    @GetMapping("/get-All")
    public ResponseEntity<Object> getAllBrokerPartyAndSegmentation(@RequestParam(name = "state", required = false) String state) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(salesBrokerCustomerAndSegmentationService.getAlleBrokerCustomerAndSegmentation(state));
        return ResponseEntity.ok(response);
    }

    /**
     * Retrieves all broker party and segmentation information with product sauda response.
     *
     * @return ResponseEntity containing a GlobalResponse with the list of all broker party and segmentation with product sauda response
     * @implNote This endpoint fetches all broker party and segmentation information with product sauda response.
     * @apiNote {@code GET /api/v1/mill-mitra/sales-broker-party/get-all-product-sauda-response}
     * @author SUNIT MAL
     * @since 21-07-25
     * @throws InvalidArgumentException if an error occurs while fetching the data
     */
    @GetMapping("/get-all-product-sauda-response")
    public ResponseEntity<Object> getAllBrokerPartyAndSegmentation() throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(salesBrokerCustomerAndSegmentationService.getAlleBrokerCustomerWithProductSaudaResponse());
        return ResponseEntity.ok(response);
    }
}
