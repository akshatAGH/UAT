/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.inward;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.inward.InwardWeightDTO;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.inward.InwardWeightService;
import com.upheadmanagment.millmitra.telemetry.annotation.TrackFeature;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(BaseController.BASE_URL + "/inbounding-weights")
public class InwardWeightController {
    @Autowired
    private InwardWeightService inwardWeightService;
    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Creates a new inward weight record.
     *
     * @param inwardWeightDTO the DTO containing details for the inward weight to be created
     * @return ResponseEntity containing a GlobalResponse with the created inward weight details
     * @throws AppException             if an application-specific error occurs
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @implNote This endpoint allows the creation of a new inward weight record in the system.
     * @apiNote {@code POST /api/v1/mill-mitra/inbounding-weights/create}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PostMapping("/create")
    public ResponseEntity<Object> createInwardWeight(
            @RequestBody @Valid InwardWeightDTO inwardWeightDTO
    ) throws AppException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setData(inwardWeightService.createShipmentWeight(
                inwardWeightDTO
        ));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /**
     * Retrieves all inward weight record.
     *
     * @return ResponseEntity containing a GlobalResponse with the list of all inward weight record
     * @implNote This endpoint fetches all inward weight record from the system.
     * @apiNote {@code GET /api/v1/mill-mitra/inbounding-weights/getAll}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/getAll")
    public ResponseEntity<Object> getAllInwardWeights() {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(inwardWeightService.getAllShipmentWeights());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Updates an existing inward weight record.
     *
     * @param inwardWeightDTO the DTO containing updated details for the inward weight
     * @return ResponseEntity containing a GlobalResponse with the updated inward weight details
     * @throws EntityNotFoundException if the inward weight record to be updated is not found
     * @throws JsonProcessingException if there is an error processing JSON data
     * @implNote This endpoint allows updating an existing inward weight record in the system.
     * @apiNote {@code PUT /api/v1/mill-mitra/inbounding-weights/update}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PutMapping("/update") // TODO: APP USE
    @TrackFeature("UPDATE_INWARD_WEIGHT")
    public ResponseEntity<Object> updateInwardWeight(
            @RequestBody @Valid InwardWeightDTO inwardWeightDTO
    ) throws EntityNotFoundException, JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(inwardWeightService.updateShipmentWeight(inwardWeightDTO));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Deletes an inward weight record by its ID.
     *
     * @param id the ID of the inward weight record to be deleted
     * @return ResponseEntity containing a GlobalResponse with the deletion status
     * @throws EntityNotFoundException if the inward weight record with the specified ID is not found
     * @implNote This endpoint deletes an inward weight record based on the provided ID.
     * @apiNote {@code DELETE /api/v1/mill-mitra/inbounding-weights/delete?id={id}}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @DeleteMapping("/delete")
    public ResponseEntity<Object> deleteInwardWeight(@Valid @RequestParam(name = "id", required = true) Long id
    ) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(inwardWeightService.deleteShipmentWeightData(
                id
        ));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }
}
