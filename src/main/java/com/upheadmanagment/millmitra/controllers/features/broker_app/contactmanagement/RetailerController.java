/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.features.broker_app.contactmanagement;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.RetailerDto;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.features.broker_app.contactmanagement.RetailerService;
import com.upheadmanagment.millmitra.telemetry.annotation.TrackFeature;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping(BaseController.BASE_URL_FEATURE + "/retailer")
public class RetailerController {

    @Autowired
    private RetailerService retailerService;

    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Retrieves all retailers.
     *
     * @param regionId the ID of the region (optional)
     * @param partyId  the ID of the party/trader (optional) – when provided, only retailers associated with this party are returned
     * @param search   optional free-text search
     * @param fromDate optional start date filter (inclusive) based on createdAt (format: yyyy-MM-dd)
     * @param toDate   optional end date filter (inclusive) based on createdAt (format: yyyy-MM-dd)
     * @return ResponseEntity containing a GlobalResponse with the retailers data
     * @implNote This endpoint fetches all retailers, optionally filtered by region ID, party ID, and/or date range.
     * @apiNote {@code GET /api/v1/mill-mitra/retailer/global/get-all}
     */
    @GetMapping("/global/get-all")
    public ResponseEntity<Object> getAllRetailers(@RequestParam(name = "regionId", required = false) Long regionId,
                                                  @RequestParam(name = "partyId", required = false) Long partyId,
                                                  @RequestParam(name = "search", required = false) String search,
                                                  @RequestParam(name = "fromDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
                                                  @RequestParam(name = "toDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) throws AppException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(retailerService.getAllRetailers(regionId, partyId, search, fromDate, toDate));
        return ResponseEntity.ok(response);
    }

    /**
     * Retrieves a paginated list of all retailers.
     *
     * @param page     the page number to retrieve (default is 0)
     * @param size     the number of records per page (default is 10)
     * @param search   optional free-text search
     * @param fromDate optional start date filter (inclusive) on createdAt (format: yyyy-MM-dd)
     * @param toDate   optional end date filter (inclusive) on createdAt (format: yyyy-MM-dd)
     * @return ResponseEntity containing a GlobalResponse with the list of retailers
     * @implNote Date filtering is pushed into the SQL query so pagination totals remain accurate.
     * @apiNote {@code GET /api/v1/mill-mitra/retailer/get}
     */
    @GetMapping("/get") // TODO : ADMIN USE
    public ResponseEntity<Object> getRetailers(@RequestParam(name = "page", defaultValue = "0", required = false) int page,
                                               @RequestParam(name = "size", defaultValue = "10", required = false) int size,
                                               @RequestParam(name = "search", required = false) String search,
                                               @RequestParam(name = "fromDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
                                               @RequestParam(name = "toDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) throws AppException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(retailerService.getAllRetailers(page, size, search, fromDate, toDate));
        return ResponseEntity.ok(response);
    }

    /**
     * Retrieves a retailer by its ID.
     *
     * @param id the ID of the retailer to fetch
     * @return ResponseEntity containing a GlobalResponse with the RetailerDTO data
     * @throws EntityNotFoundException if no retailer is found for the given ID
     * @implNote This endpoint fetches retailer details based on the provided ID.
     * @apiNote {@code GET /api/v1/mill-mitra/retailer/get-by-id?id={id}}
     */
    @GetMapping("/get-by-id")
    public ResponseEntity<Object> getRetailerById(@RequestParam(name = "id") Long id) throws EntityNotFoundException {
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
     * @throws AppException            if an error occurs while creating the retailer
     * @throws EntityNotFoundException if a required entity is not found during creation
     * @implNote This endpoint allows the creation of a new retailer.
     * @apiNote {@code POST /api/v1/mill-mitra/retailer/create}
     */
    @PostMapping("/create")
    @TrackFeature("RETAILER_CREATE")
    public ResponseEntity<Object> createRetailer(@RequestBody @Valid RetailerDto retailerDTO) throws AppException, EntityNotFoundException {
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
     * @throws EntityNotFoundException if no retailer is found for the given ID
     * @implNote This endpoint deletes a retailer based on the provided ID.
     * @apiNote {@code DELETE /api/v1/mill-mitra/retailer/delete?id={id}}
     */
    @DeleteMapping("/delete")
    public ResponseEntity<Object> deleteRetailer(@RequestParam(name = "id") Long id) throws EntityNotFoundException {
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
     * @throws EntityNotFoundException if the retailer to be updated is not found
     * @implNote This endpoint allows the update of an existing retailer.
     * @apiNote {@code PUT /api/v1/mill-mitra/retailer/update}
     */
    @PutMapping("/update")
    @TrackFeature("RETAILER_UPDATE")
    public ResponseEntity<Object> updateRetailer(@RequestBody @Valid RetailerDto retailerDTO) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(retailerService.updateRetailer(retailerDTO));
        return ResponseEntity.ok(response);
    }

    //    @PatchMapping("/assign-trader")
    @RequestMapping(
            value = "/assign-trader",
            method = {RequestMethod.POST, RequestMethod.PATCH}
    ) // TODO : ADMIN USE
    public ResponseEntity<Object> assignTraderToRetailer(
            @RequestParam("retailerId") Long retailerId,
            @RequestParam("traderId") Long traderId
    ) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(retailerService.associatedTrader(retailerId, traderId));
        return ResponseEntity.ok(response);
    }

}

