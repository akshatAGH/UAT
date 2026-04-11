/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.sauda;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.sauda.purchase.SaudaIdParameterDTO;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.sauda.purchase.SaudaIdParameterService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(BaseController.BASE_URL + "/saudaIdParameter")
public class SaudaIdParameterController {

    @Autowired
    private SaudaIdParameterService saudaIdParameterService;

    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Creates a new Sauda ID parameter.
     *
     * @param saudaIdParameterDTO the DTO containing details of the Sauda ID parameter to be created
     * @return ResponseEntity containing a GlobalResponse with the created Sauda ID parameter details
     * @throws AppException             if an application-specific error occurs
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @implNote This endpoint allows the creation of a new Sauda ID parameter.
     * @apiNote {@code POST /api/v1/mill-mitra/saudaIdParameter/create}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PostMapping("/create")
    public ResponseEntity<Object> createSaudaIdParameter(@RequestBody @Valid SaudaIdParameterDTO saudaIdParameterDTO) throws AppException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setData(saudaIdParameterService.createSaudaIdParameter(saudaIdParameterDTO));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /**
     * Retrieves all Sauda ID parameters.
     *
     * @return ResponseEntity containing a GlobalResponse with the list of all Sauda ID parameters
     * @throws InvalidArgumentException if an error occurs while fetching the data
     * @implNote This endpoint fetches all Sauda ID parameters from the system.
     * @apiNote {@code GET /api/v1/mill-mitra/saudaIdParameter/getAll}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/getAll") // TODO : ADMIN USE
    public ResponseEntity<Object> getAllSaudaIdParameters() throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(saudaIdParameterService.getAllSaudaIdParameters());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Updates an existing Sauda ID parameter.
     *
     * @param saudaIdParameterDTO the DTO containing updated details of the Sauda ID parameter
     * @return ResponseEntity containing a GlobalResponse with the updated Sauda ID parameter details
     * @throws EntityNotFoundException  if the Sauda ID parameter with the specified ID is not found
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @throws AppException             if an application-specific error occurs
     * @implNote This endpoint allows the update of an existing Sauda ID parameter.
     * @apiNote {@code PUT /api/v1/mill-mitra/saudaIdParameter/update}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PutMapping("/update")
    public ResponseEntity<Object> updateSaudaIdParameter(@RequestBody @Valid SaudaIdParameterDTO saudaIdParameterDTO) throws EntityNotFoundException, InvalidArgumentException, AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(saudaIdParameterService.updateSaudaIdParameter(saudaIdParameterDTO));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Deletes a Sauda ID parameter by its ID.
     *
     * @param id the ID of the Sauda ID parameter to delete
     * @return ResponseEntity containing a GlobalResponse with the deletion status
     * @throws EntityNotFoundException  if the Sauda ID parameter with the specified ID is not found
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @implNote This endpoint allows the deletion of a Sauda ID parameter from the system.
     * @apiNote {@code DELETE /api/v1/mill-mitra/saudaIdParameter/delete?id={id}}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @DeleteMapping("/delete")
    public ResponseEntity<Object> deleteSaudaIdParameter(@Valid @RequestParam(name = "id", required = true) Long id) throws EntityNotFoundException, InvalidArgumentException {
        saudaIdParameterService.deleteSaudaIdParameter(id);
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }
}
