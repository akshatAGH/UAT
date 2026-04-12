/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.contactmanagement;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.BrokerDTO;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.contactmanagement.SalesBrokerCustomerAndSegmentationService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(BaseController.BASE_URL + "/sales-broker")
public class SalesBrokerController {

    @Autowired
    private SalesBrokerCustomerAndSegmentationService salesBrokerCustomerAndSegmentationService;
    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Retrieves all brokers with optional pagination and state filtering.
     *
     * @param page  the page number to retrieve (default is 0)
     * @param size  the number of record per page (default is 0, which means no pagination)
     * @param state the state to filter brokers by (optional)
     * @return ResponseEntity containing a GlobalResponse with the list of brokers
     * @throws InvalidArgumentException if an error occurs while fetching the data
     * @implNote This endpoint fetches all brokers, optionally paginated and filtered by state.
     * @apiNote {@code GET /api/v1/mill-mitra/sales-broker/get?page={page}&size={size}&state={state}}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/get") // TODO: APP USE
    public ResponseEntity<Object> getBroker(@RequestParam(name = "page", defaultValue = "0", required = false) int page,
                                            @RequestParam(name = "size", defaultValue = "0", required = false) int size,
                                            @RequestParam(name = "state", required = false) String state,
                                            @RequestParam(name = "search", required = false) String search) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        if (size == 0)
            response.setData(salesBrokerCustomerAndSegmentationService.getAllBroker(state, search));
        else
            response.setData(salesBrokerCustomerAndSegmentationService.getAllBroker(page, size, search));
        return ResponseEntity.ok(response);
    }

    /**
     * Retrieves a broker by its ID.
     *
     * @param id the ID of the broker to retrieve
     * @return ResponseEntity containing a GlobalResponse with the broker details
     * @throws InvalidArgumentException if an error occurs while fetching the data
     * @throws EntityNotFoundException  if no broker is found with the given ID
     * @implNote This endpoint fetches broker information based on the provided ID.
     * @apiNote {@code GET /api/v1/mill-mitra/sales-broker/get-by-id?id={id}}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/get-by-id") // TODO: APP USE
    public ResponseEntity<Object> getById(@RequestParam(name = "id") Long id) throws InvalidArgumentException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(salesBrokerCustomerAndSegmentationService.getBrokerById(id));
        return ResponseEntity.ok(response);
    }

    /**
     * Creates a new broker.
     *
     * @param brokerDTO the DTO containing details for the broker to be created
     * @return ResponseEntity containing a GlobalResponse with the created broker details
     * @throws AppException             if an application-specific error occurs
     * @throws EntityNotFoundException  if an entity required for creation is not found
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @implNote This endpoint allows the creation of a new broker record in the system.
     * @apiNote {@code POST /api/v1/mill-mitra/sales-broker/create}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PostMapping("/create")
    public ResponseEntity<Object> createBroker(@RequestBody @Valid BrokerDTO brokerDTO) throws AppException, EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setData(salesBrokerCustomerAndSegmentationService.createBroker(brokerDTO));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /**
     * Updates the language preference of a customer identified by their WhatsApp number.
     *
     * @param whatsappNumber     the WhatsApp number of the customer
     * @param languagePreference the new language preference to be set
     * @return ResponseEntity containing a GlobalResponse with the updated customer details
     * @throws AppException            if an application-specific error occurs
     * @throws EntityNotFoundException if no customer is found with the given WhatsApp number
     * @implNote This endpoint allows updating the language preference for a customer.
     * @apiNote {@code PUT /api/v1/mill-mitra/sales-broker/update/language-preference/customer}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PutMapping("/update/language-preference/customer")
    public ResponseEntity<Object> updateCustomerLanguagePreference(@RequestBody String whatsappNumber, @RequestBody String languagePreference) throws AppException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(salesBrokerCustomerAndSegmentationService.updatePartyLanguagePreferenceByWhatsappNumber(whatsappNumber, languagePreference));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    /**
     * Deletes a broker by its ID.
     *
     * @param id the ID of the broker to delete
     * @return ResponseEntity containing a GlobalResponse with the deletion status
     * @throws AppException             if an application-specific error occurs
     * @throws EntityNotFoundException  if no broker is found with the given ID
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @implNote This endpoint allows the deletion of a broker record from the system.
     * @apiNote {@code DELETE /api/v1/mill-mitra/sales-broker/delete?id={id}}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @DeleteMapping("/delete")
    public ResponseEntity<Object> deleteBroker(@RequestParam(name = "id") Long id) throws AppException, EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(salesBrokerCustomerAndSegmentationService.deleteBroker(id));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    /**
     * Updates an existing broker.
     *
     * @param brokerDTO the DTO containing updated details for the broker
     * @return ResponseEntity containing a GlobalResponse with the updated broker details
     * @throws AppException             if an application-specific error occurs
     * @throws EntityNotFoundException  if no broker is found with the given ID
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @implNote This endpoint allows updating an existing broker record in the system.
     * @apiNote {@code PUT /api/v1/mill-mitra/sales-broker/update}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PutMapping("/update") // TODO: APP USE
    public ResponseEntity<Object> updateBroker(@RequestBody BrokerDTO brokerDTO) throws AppException, EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(salesBrokerCustomerAndSegmentationService.updateBroker(brokerDTO));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    /**
     * Adds a broker to specified segments.
     *
     * @param brokerDTO the DTO containing details of the broker and segments to be added
     * @return ResponseEntity containing a GlobalResponse with the updated broker details
     * @throws AppException             if an application-specific error occurs
     * @throws EntityNotFoundException  if no broker is found with the given ID
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @implNote This endpoint allows adding a broker to specified segments.
     * @apiNote {@code PUT /api/v1/mill-mitra/sales-broker/add-in-segment}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PutMapping("/add-in-segment")
    public ResponseEntity<Object> addInSegment(@RequestBody BrokerDTO brokerDTO) throws AppException, EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(salesBrokerCustomerAndSegmentationService.addBrokerInSegments(brokerDTO));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }
}
