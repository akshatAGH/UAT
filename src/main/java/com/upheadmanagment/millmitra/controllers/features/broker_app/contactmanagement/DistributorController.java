/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.features.broker_app.contactmanagement;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.CustomerDto;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.features.broker_app.contactmanagement.DistributorService;
import com.upheadmanagment.millmitra.telemetry.annotation.TrackFeature;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * DistributorController - Controller for managing distributor related operations.
 *
 * @implNote Distributor entity uses Party ID as primary key (shared primary key mapping)
 * @since 17-12-25
 */
@RestController
@RequestMapping(BaseController.BASE_URL_FEATURE + "/distributors")
@RequiredArgsConstructor
public class DistributorController implements BaseController {

    private final DistributorService distributorService;
    private final MassagesUtil massagesUtil;

    /**
     * createDistributor - Creates a distributor using Customer ID.
     *
     * @param customerId ID of the customer to be converted into distributor
     * @return ResponseEntity with success message
     */
    @PostMapping("/create")
    @TrackFeature("DISTRIBUTOR_CREATE")
    public ResponseEntity<GlobalResponse<CustomerDto>> createDistributor(@RequestParam("partyId") Long customerId) {
        GlobalResponse<CustomerDto> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setData(distributorService.createDistributor(customerId));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * getAllDistributors - Fetches all distributors.
     *
     * @return ResponseEntity containing list of distributors
     */
    @GetMapping("/get")
    public ResponseEntity<Object> getAllDistributors(
            @RequestParam(name = "page", defaultValue = "0", required = false) int page,
            @RequestParam(name = "size", defaultValue = "10", required = false) int size,
            @RequestParam(name = "search", required = false) String search
    ) throws AppException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(distributorService.getAllDistributors(page, size, search));
        return ResponseEntity.ok(response);
    }

    /**
     * deleteDistributor - Deletes distributor by Customer ID.
     *
     * @param customerId Customer ID
     * @return ResponseEntity with success message
     */
    @DeleteMapping("/delete")
    public ResponseEntity<GlobalResponse<CustomerDto>> deleteDistributor(@RequestParam("partyId") Long customerId) {
        GlobalResponse<CustomerDto> response = new GlobalResponse<>();
        response.setData(distributorService.deleteDistributor(customerId));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    /**
     * assignSalesManager - Assigns a single sales manager to a distributor.
     *
     * @param distributorId  Distributor ID
     * @param salesManagerId Sales Manager ID
     * @return ResponseEntity with updated distributor
     */
    @PostMapping("/{distributorId}/sales-manager/{salesManagerId}")
    @TrackFeature("DISTRIBUTOR_ASSIGN_SALES_MANAGER")
    public ResponseEntity<GlobalResponse<CustomerDto>> assignSalesManager(
            @PathVariable Long distributorId,
            @PathVariable Long salesManagerId) {
        GlobalResponse<CustomerDto> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(distributorService.assignSalesManager(distributorId, salesManagerId));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    /**
     * assignMultipleSalesManagers - Assigns multiple sales managers to a distributor.
     *
     * @param distributorId   Distributor ID
     * @param salesManagerIds List of Sales Manager IDs
     * @return ResponseEntity with updated distributor
     */
    @PostMapping("/{distributorId}/sales-managers")
    @TrackFeature("DISTRIBUTOR_ASSIGN_SALES_MANAGERS")
    public ResponseEntity<GlobalResponse<CustomerDto>> assignMultipleSalesManagers(
            @PathVariable Long distributorId,
            @RequestBody List<Long> salesManagerIds) {
        GlobalResponse<CustomerDto> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(distributorService.assignMultipleSalesManagers(distributorId, salesManagerIds));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    /**
     * unassignSalesManager - Removes a sales manager from a distributor.
     *
     * @param distributorId  Distributor ID
     * @param salesManagerId Sales Manager ID
     * @return ResponseEntity with updated distributor
     */
    @DeleteMapping("/{distributorId}/sales-manager/{salesManagerId}")
    public ResponseEntity<GlobalResponse<CustomerDto>> unassignSalesManager(
            @PathVariable Long distributorId,
            @PathVariable Long salesManagerId) {
        GlobalResponse<CustomerDto> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(distributorService.unassignSalesManager(distributorId, salesManagerId));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    /**
     * updateSalesManagers - Updates the complete list of sales managers for a distributor.
     *
     * @param distributorId   Distributor ID
     * @param salesManagerIds New list of Sales Manager IDs
     * @return ResponseEntity with updated distributor
     */
    @PutMapping("/{distributorId}/sales-managers")
    @TrackFeature("DISTRIBUTOR_UPDATE_SALES_MANAGERS")
    public ResponseEntity<GlobalResponse<CustomerDto>> updateSalesManagers(
            @PathVariable Long distributorId,
            @RequestBody List<Long> salesManagerIds) {
        GlobalResponse<CustomerDto> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(distributorService.updateSalesManagers(distributorId, salesManagerIds));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }
}
