/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.contactmanagement;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.PartyDto;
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
@RequestMapping(BaseController.BASE_URL + "/party")
public class PartyController {

    @Autowired
    private BrokerPartyAndSegmentationService brokerPartyAndSegmentationService;
    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Retrieves all brokers with optional pagination and state filtering.
     *
     * @param page  the page number to retrieve (default is 0)
     * @param size  the number of record per page (default is 0, which means no pagination)
     * @param state the state to filter brokers by (optional)
     * @return ResponseEntity containing a GlobalResponse with the list of brokers
     * @implNote This endpoint fetches all brokers, optionally paginated and filtered by state.
     * @apiNote {@code GET /api/v1/mill-mitra/party/get?page={page}&size={size}&state={state}}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/get")
    public ResponseEntity<Object> getBroker(@RequestParam(name = "page", defaultValue = "0", required = false) int page,
                                            @RequestParam(name = "size", defaultValue = "0", required = false) int size,
                                            @RequestParam(name = "state", required = false) String state,
                                            @RequestParam(name = "search", required = false) String search) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        if (size == 0)
            response.setData(brokerPartyAndSegmentationService.getAllParty(state, search));
        else
            response.setData(brokerPartyAndSegmentationService.getAllParty(page, size, search));
        return ResponseEntity.ok(response);
    }

    /**
     * Retrieves a broker by its ID.
     *
     * @param id the ID of the broker to retrieve
     * @return ResponseEntity containing a GlobalResponse with the broker details
     * @throws InvalidArgumentException if the provided ID is invalid
     * @throws EntityNotFoundException  if no broker is found with the given ID
     * @implNote This endpoint fetches a broker based on the provided ID.
     * @apiNote {@code GET /api/v1/mill-mitra/party/get-by-id?id={id}}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/get-by-id") // TODO: APP USE
    public ResponseEntity<Object> getById(@RequestParam(name = "id") Long id) throws InvalidArgumentException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(brokerPartyAndSegmentationService.partGetById(id));
        return ResponseEntity.ok(response);
    }

    /**
     * Creates a new broker.
     *
     * @param partyDto the DTO containing details for the broker to be created
     * @return ResponseEntity containing a GlobalResponse with the created broker details
     * @throws AppException            if an application-specific error occurs
     * @throws EntityNotFoundException if the broker to be created is not found
     * @implNote This endpoint allows the creation of a new broker record in the system.
     * @apiNote {@code POST /api/v1/mill-mitra/party/create}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PostMapping("/create")
    public ResponseEntity<Object> createBroker(@RequestBody @Valid PartyDto partyDto) throws AppException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setData(brokerPartyAndSegmentationService.createParty(partyDto));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /**
     * Updates an existing broker.
     *
     * @param partyDto the DTO containing updated details for the broker
     * @return ResponseEntity containing a GlobalResponse with the updated broker details
     * @throws AppException            if an application-specific error occurs
     * @throws EntityNotFoundException if the broker to be updated is not found
     * @implNote This endpoint allows updating an existing broker record in the system.
     * @apiNote {@code PUT /api/v1/mill-mitra/party/update}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PutMapping("/update") // TODO: APP USE
    public ResponseEntity<Object> updateBroker(@RequestBody PartyDto partyDto) throws AppException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(brokerPartyAndSegmentationService.updateParty(partyDto));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    /**
     * Deletes a broker by its ID.
     *
     * @param id the ID of the broker to delete
     * @return ResponseEntity containing a GlobalResponse with the deletion status
     * @throws EntityNotFoundException if no broker is found with the given ID
     * @implNote This endpoint deletes a broker based on the provided ID.
     * @apiNote {@code DELETE /api/v1/mill-mitra/party/delete?id={id}}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @DeleteMapping("/delete")
    public ResponseEntity<Object> deleteBroker(@RequestParam(name = "id") Long id) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(brokerPartyAndSegmentationService.deleteParty(id));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    /**
     * Adds a party to segments.
     *
     * @param partyDto the DTO containing details of the party to be added to segments
     * @return ResponseEntity containing a GlobalResponse with the updated party details
     * @throws EntityNotFoundException if the party to be added is not found
     * @implNote This endpoint allows adding a party to specified segments.
     * @apiNote {@code PUT /api/v1/mill-mitra/party/add-in-segment}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PutMapping("/add-in-segment") // TODO: APP USE
    public ResponseEntity<Object> addInSegment(@RequestBody PartyDto partyDto) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(brokerPartyAndSegmentationService.addPartyInSegments(partyDto));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }
}
