/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.contactmanagement;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.SegmentationDTO;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.RetailerDto;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.contactmanagement.RetailerService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(BaseController.BASE_URL + "/retailer")
public class RetailerController {

    @Autowired
    private RetailerService retailerService;

    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Retrieves all retailers.
     *
     * @param regionId the ID of the region (optional)
     * @return ResponseEntity containing a GlobalResponse with the retailers data
     * @implNote This endpoint fetches all retailers, optionally filtered by region ID.
     * @apiNote {@code GET /api/v1/mill-mitra/retailer/global/get-all}
     * @throws InvalidArgumentException if an error occurs while fetching the data
     */
    @GetMapping("/global/get-all")
    public ResponseEntity<Object> getAllRetailers(@RequestParam(name = "regionId", required = false) Long regionId) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(retailerService.getAllRetailers(regionId));
        return ResponseEntity.ok(response);
    }

    /**
     * Retrieves a paginated list of all retailers.
     *
     * @param page the page number to retrieve (default is 0)
     * @param size the number of records per page (default is 10)
     * @return ResponseEntity containing a GlobalResponse with the list of retailers
     * @implNote This endpoint fetches all retailers with pagination support.
     * @apiNote {@code GET /api/v1/mill-mitra/retailer/get}
     * @throws InvalidArgumentException if the provided pagination parameters are invalid
     */
    @GetMapping("/get")
    public ResponseEntity<Object> getRetailers(@RequestParam(name = "page", defaultValue = "0", required = false) int page,
                                               @RequestParam(name = "size", defaultValue = "10", required = false) int size) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(retailerService.getAllRetailers(page, size));
        return ResponseEntity.ok(response);
    }

    /**
     * Retrieves a retailer by its ID.
     *
     * @param id the ID of the retailer to fetch
     * @return ResponseEntity containing a GlobalResponse with the RetailerDTO data
     * @implNote This endpoint fetches retailer details based on the provided ID.
     * @apiNote {@code GET /api/v1/mill-mitra/retailer/get-by-id?id={id}}
     * @throws EntityNotFoundException if no retailer is found for the given ID
     * @throws InvalidArgumentException if the provided ID is invalid
     */
    @GetMapping("/get-by-id")
    public ResponseEntity<Object> getRetailerById(@RequestParam(name = "id") Long id) throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(retailerService.getRetailerById(id));
        return ResponseEntity.ok(response);
    }

    /**
     * Creates a new retailer.
     *
     * @param retailerDTO the DTO containing details of the retailer to be created
     * @return ResponseEntity containing a GlobalResponse with the created RetailerDTO details
     * @implNote This endpoint allows the creation of a new retailer.
     * @apiNote {@code POST /api/v1/mill-mitra/retailer/create}
     * @throws AppException if an error occurs while creating the retailer
     * @throws EntityNotFoundException if a required entity is not found during creation
     * @throws InvalidArgumentException if the provided retailer details are invalid
     */
    @PostMapping("/create")
    public ResponseEntity<Object> createRetailer(@RequestBody @Valid RetailerDto retailerDTO) throws AppException, EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setData(retailerService.createRetailer(retailerDTO));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /**
     * Deletes a retailer by its ID.
     *
     * @param id the ID of the retailer to be deleted
     * @return ResponseEntity containing a GlobalResponse with the deletion status
     * @implNote This endpoint deletes a retailer based on the provided ID.
     * @apiNote {@code DELETE /api/v1/mill-mitra/retailer/delete?id={id}}
     * @throws EntityNotFoundException if no retailer is found for the given ID
     * @throws InvalidArgumentException if the provided ID is invalid
     */
    @DeleteMapping("/delete")
    public ResponseEntity<Object> deleteRetailer(@RequestParam(name = "id") Long id) throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(retailerService.deleteRetailer(id));
        return ResponseEntity.ok(response);
    }

    /**
     * Updates an existing retailer.
     *
     * @param retailerDTO the DTO containing updated details of the retailer
     * @return ResponseEntity containing a GlobalResponse with the updated RetailerDTO details
     * @implNote This endpoint allows the update of an existing retailer.
     * @apiNote {@code PUT /api/v1/mill-mitra/retailer/update}
     * @throws EntityNotFoundException if the retailer to be updated is not found
     * @throws InvalidArgumentException if the provided retailer details are invalid
     */
    @PutMapping("/update")
    public ResponseEntity<Object> updateRetailer(@RequestBody @Valid RetailerDto retailerDTO) throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(retailerService.updateRetailer(retailerDTO));
        return ResponseEntity.ok(response);
    }

}

