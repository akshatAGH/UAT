/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.inventory;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.inventory.RequisitionIdParameterDTO;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.inventory.RequisitionIdParameterService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(BaseController.BASE_URL + "/requisitionIdParameter")
public class RequisitionIdParameterController {

    @Autowired
    private RequisitionIdParameterService requisitionIdParameterService;

    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Creates a new requisition ID parameter.
     *
     * @param requisitionIdParameterDTO the DTO containing details for the requisition ID parameter to be created
     * @return ResponseEntity containing a GlobalResponse with the created requisition ID parameter details
     * @implNote This endpoint allows the creation of a new requisition ID parameter in the system.
     * @apiNote {@code POST /api/v1/mill-mitra/requisitionIdParameter/create}
     * @author SUNIT MAL
     * @since 21-07-25
     * @throws AppException if an application-specific error occurs
     * @throws InvalidArgumentException if the provided arguments are invalid
     */
    @PostMapping("/create")
    public ResponseEntity<Object> createRequisitionIdParameter(@RequestBody @Valid RequisitionIdParameterDTO requisitionIdParameterDTO) throws AppException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setData(requisitionIdParameterService.createRequisitionIdParameter(requisitionIdParameterDTO));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /**
     * Retrieves all requisition ID parameters.
     *
     * @return ResponseEntity containing a GlobalResponse with the list of all requisition ID parameters
     * @implNote This endpoint fetches all requisition ID parameters from the system.
     * @apiNote {@code GET /api/v1/mill-mitra/requisitionIdParameter/getAll}
     * @author SUNIT MAL
     * @since 21-07-25
     * @throws InvalidArgumentException if an error occurs while fetching the data
     */
    @GetMapping("/getAll")
    public ResponseEntity<Object> getAllRequisitionIdParameters() throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(requisitionIdParameterService.getAllRequisitionIdParameters());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Updates an existing requisition ID parameter.
     *
     * @param requisitionIdParameterDTO the DTO containing updated details for the requisition ID parameter
     * @return ResponseEntity containing a GlobalResponse with the updated requisition ID parameter details
     * @implNote This endpoint allows the update of an existing requisition ID parameter in the system.
     * @apiNote {@code PUT /api/v1/mill-mitra/requisitionIdParameter/update}
     * @author SUNIT MAL
     * @since 21-07-25
     * @throws EntityNotFoundException if no requisition ID parameter is found with the given ID
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @throws AppException if an application-specific error occurs
     */
    @PutMapping("/update")
    public ResponseEntity<Object> updateRequisitionIdParameter(@RequestBody @Valid RequisitionIdParameterDTO requisitionIdParameterDTO) throws EntityNotFoundException, InvalidArgumentException, AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(requisitionIdParameterService.updateRequisitionIdParameter(requisitionIdParameterDTO));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Deletes a requisition ID parameter by its ID.
     *
     * @param id the ID of the requisition ID parameter to delete
     * @return ResponseEntity containing a GlobalResponse with the deletion status
     * @implNote This endpoint allows the deletion of a requisition ID parameter from the system.
     * @apiNote {@code DELETE /api/v1/mill-mitra/requisitionIdParameter/delete?id={id}}
     * @author SUNIT MAL
     * @since 21-07-25
     * @throws EntityNotFoundException if no requisition ID parameter is found with the given ID
     * @throws InvalidArgumentException if the provided arguments are invalid
     */
    @DeleteMapping("/delete")
    public ResponseEntity<Object> deleteRequisitionIdParameter(@Valid @RequestParam(name = "id", required = true) Long id) throws EntityNotFoundException, InvalidArgumentException {
        requisitionIdParameterService.deleteRequisitionIdParameter(id);
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }
}
