/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.contactmanagement;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.helper.BrokerCustomerPagedResponse;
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
     * @throws InvalidArgumentException if an error occurs while fetching the data
     * @implNote This endpoint fetches all favorite broker party and segmentation information, optionally filtered by state.
     * @apiNote {@code GET /api/v1/mill-mitra/sales-broker-party/get-All-favourite?state={state}}
     * @author SUNIT MAL
     * @since 21-07-25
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
     * @throws InvalidArgumentException if an error occurs while fetching the data
     * @implNote This endpoint fetches all broker party and segmentation information, optionally filtered by state.
     * @apiNote {@code GET /api/v1/mill-mitra/sales-broker-party/get-All?state={state}}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/get-All") // TODO: APP USE
    public ResponseEntity<Object> getAllBrokerPartyAndSegmentation(@RequestParam(name = "state", required = false) String state) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(salesBrokerCustomerAndSegmentationService.getAlleBrokerCustomerAndSegmentation(state));
        return ResponseEntity.ok(response);
    }

    /**
     * Retrieves all broker party and segmentation information with product sauda response,
     * with optional search by name or contact number and pagination.
     *
     * @param search optional keyword matched against name, contactNumber, and whatsappNumber (case-insensitive)
     * @param page   zero-based page index (default: 0)
     * @param size   number of items per page (default: 10)
     * @return ResponseEntity containing a GlobalResponse with broker and customer lists under {@code data},
     * and separate pagination info for each under {@code pagination}
     * @throws InvalidArgumentException if an error occurs while fetching the data
     * @implNote This endpoint fetches all broker party and segmentation information with product sauda response.
     * @apiNote {@code GET /api/v1/mill-mitra/sales-broker-party/get-all-product-sauda-response}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/get-all-product-sauda-response") // TODO: APP USE
    public ResponseEntity<Object> getAllBrokerPartyAndSegmentation(
            @RequestParam(name = "search", required = false) String search,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "10") int size) throws InvalidArgumentException {
        BrokerCustomerPagedResponse result =
                salesBrokerCustomerAndSegmentationService.getAlleBrokerCustomerWithProductSaudaResponse(search, page, size);
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(result.data());
        response.setPagination(result.pagination());
        return ResponseEntity.ok(response);
    }
}
