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
import com.upheadmanagment.millmitra.service.contactmanagement.BrokerPartyAndSegmentationService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(BaseController.BASE_URL + "/broker")
public class BrokerController {

    @Autowired
    private BrokerPartyAndSegmentationService brokerPartyAndSegmentationService;
    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Retrieves a list of brokers with optional pagination and state filtering.
     *
     * @param page  the page number for pagination (default is 0)
     * @param size  the size of each page (default is 0, which means no pagination)
     * @param state the state to filter brokers by (optional)
     * @return a ResponseEntity containing a GlobalResponse with the list of brokers
     * @throws InvalidArgumentException if there are issues with the provided arguments
     * @implNote This endpoint allows retrieval of brokers, either all or paginated based on the provided parameters.
     * @apiNote {@code GET /api/v1/mill-mitra/broker/get?page={page}&size={size}&state={state}}
     * @author SUNIT MAL
     * @since 2024-10-01
     */
    @GetMapping("/get")
    public ResponseEntity<Object> getBroker(@RequestParam(name = "page", defaultValue = "0", required = false) int page,
                                            @RequestParam(name = "size", defaultValue = "0", required = false) int size,
                                            @RequestParam(name = "state", required = false) String state,
                                            @RequestParam(name = "search", required = false) String search) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        if (size == 0)
            response.setData(brokerPartyAndSegmentationService.getAllBroker(state, search));
        else
            response.setData(brokerPartyAndSegmentationService.getAllBroker(page, size, search));
        return ResponseEntity.ok(response);
    }

    /**
     * Retrieves a broker by its ID.
     *
     * @param id the ID of the broker to retrieve
     * @return a ResponseEntity containing a GlobalResponse with the broker details
     * @throws InvalidArgumentException if the provided ID is invalid
     * @throws EntityNotFoundException  if no broker is found with the given ID
     * @implNote This endpoint allows retrieval of a specific broker by its ID.
     * @apiNote {@code GET /api/v1/mill-mitra/broker/get-by-id?id={id}}
     * @author SUNIT MAL
     * @since 2024-10-01
     */
    @GetMapping("/get-by-id") // TODO: APP USE
    public ResponseEntity<Object> getById(@RequestParam(name = "id") Long id) throws InvalidArgumentException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(brokerPartyAndSegmentationService.getBrokerById(id));
        return ResponseEntity.ok(response);
    }

    /**
     * Creates a new broker.
     *
     * @param brokerDTO the DTO containing broker details
     * @return a ResponseEntity containing a GlobalResponse with the created broker details
     * @throws AppException            if there is an application-specific error
     * @throws EntityNotFoundException if a required entity is not found
     * @implNote This endpoint allows creation of a new broker in the system.
     * @apiNote {@code POST /api/v1/mill-mitra/broker/create}
     * @author SUNIT MAL
     * @since 2024-10-01
     */
    @PostMapping("/create")
    public ResponseEntity<Object> createBroker(@RequestBody @Valid BrokerDTO brokerDTO) throws AppException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setData(brokerPartyAndSegmentationService.createBroker(brokerDTO));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /**
     * Updates the language preference of a party by its WhatsApp number.
     *
     * @param whatsappNumber     the WhatsApp number of the party
     * @param languagePreference the new language preference to set
     * @return a ResponseEntity containing a GlobalResponse with the updated party details
     * @throws AppException            if there is an application-specific error
     * @throws EntityNotFoundException if no party is found with the given WhatsApp number
     * @implNote This endpoint allows updating the language preference of a party based on its WhatsApp number.
     * @apiNote {@code PUT /api/v1/mill-mitra/broker/update/language-preference/party}
     * @author SUNIT MAL
     * @since 2024-10-01
     */
    @PutMapping("/update/language-preference/party")
    public ResponseEntity<Object> updatePartyLanguagePreference(@RequestBody String whatsappNumber, @RequestBody String languagePreference) throws AppException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(brokerPartyAndSegmentationService.updatePartyLanguagePreferenceByWhatsappNumber(whatsappNumber, languagePreference));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    /**
     * Updates the language preference of a broker by its WhatsApp number.
     *
     * @param whatsappNumber     the WhatsApp number of the broker
     * @param languagePreference the new language preference to set
     * @return a ResponseEntity containing a GlobalResponse with the updated broker details
     * @throws AppException            if there is an application-specific error
     * @throws EntityNotFoundException if no broker is found with the given WhatsApp number
     * @implNote This endpoint allows updating the language preference of a broker based on its WhatsApp number.
     * @apiNote {@code PUT /api/v1/mill-mitra/broker/update/language-preference/broker}
     * @author SUNIT MAL
     * @since 2024-10-01
     */
    @PutMapping("/update/language-preference/broker")
    public ResponseEntity<Object> updateBrokerLanguagePreference(@RequestBody String whatsappNumber, @RequestBody String languagePreference) throws AppException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(brokerPartyAndSegmentationService.updateBrokerLanguagePreferenceByWhatsappNumber(whatsappNumber, languagePreference));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    /**
     * Updates an existing broker.
     *
     * @param brokerDTO the DTO containing updated broker details
     * @return a ResponseEntity containing a GlobalResponse with the updated broker details
     * @throws AppException             if there is an application-specific error
     * @throws EntityNotFoundException  if the broker to be updated is not found
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @implNote This endpoint allows updating an existing broker in the system.
     * @apiNote {@code PUT /api/v1/mill-mitra/broker/update}
     * @author SUNIT MAL
     * @since 2024-10-01
     */
    @PutMapping("/update") // TODO: APP USE
    public ResponseEntity<Object> updateBroker(@RequestBody BrokerDTO brokerDTO) throws AppException, EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(brokerPartyAndSegmentationService.updateBroker(brokerDTO));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    /**
     * Adds a broker to specified segments.
     *
     * @param brokerDTO the DTO containing broker details and segments to add
     * @return a ResponseEntity containing a GlobalResponse with the updated broker details
     * @throws AppException             if there is an application-specific error
     * @throws EntityNotFoundException  if the broker or segments are not found
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @implNote This endpoint allows adding a broker to specified segments.
     * @apiNote {@code PUT /api/v1/mill-mitra/broker/add-in-segment}
     * @author SUNIT MAL
     * @since 2024-10-01
     */
    @PutMapping("/add-in-segment") // TODO: APP USE
    public ResponseEntity<Object> addInSegment(@RequestBody BrokerDTO brokerDTO) throws AppException, EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(brokerPartyAndSegmentationService.addBrokerInSegments(brokerDTO));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    /**
     * Deletes a broker by its ID.
     *
     * @param id the ID of the broker to delete
     * @return a ResponseEntity containing a GlobalResponse with the deletion status
     * @throws AppException             if there is an application-specific error
     * @throws EntityNotFoundException  if no broker is found with the given ID
     * @throws InvalidArgumentException if the provided ID is invalid
     * @implNote This endpoint allows deletion of a broker by its ID.
     * @apiNote {@code DELETE /api/v1/mill-mitra/broker/delete?id={id}}
     * @author SUNIT MAL
     * @since 2024-10-01
     */
    @DeleteMapping("/delete")
    public ResponseEntity<Object> deleteBroker(@RequestParam(name = "id") Long id) throws AppException, EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(brokerPartyAndSegmentationService.deleteBroker(id));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }
}
