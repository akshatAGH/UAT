/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.features.contactmanagement;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.service.features.contactmanagement.DistributorService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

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
     * createDistributor - Creates a distributor using Party ID.
     *
     * @param partyId ID of the party to be converted into distributor
     * @return ResponseEntity with success message
     */
    @PostMapping("/create")
    public ResponseEntity<GlobalResponse<Void>> createDistributor(
            @RequestParam Long partyId) throws AppException {

        distributorService.createDistributor(partyId);

        GlobalResponse<Void> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(
                massagesUtil.languageProcess("global.success.message", null)
        );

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
            @RequestParam(name = "size", defaultValue = "10", required = false) int size
    ) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(
                massagesUtil.languageProcess("global.success.message", null)
        );

        response.setData(distributorService.getAllDistributors(page, size));

        return ResponseEntity.ok(response);
    }

    /**
     * deleteDistributor - Deletes distributor by Party ID.
     *
     * @param partyId Party ID / il ID
     * @return ResponseEntity with success message
     */
    @DeleteMapping("/delete")
    public ResponseEntity<GlobalResponse<Void>> deleteDistributor(
            @RequestParam Long partyId) throws AppException {

        distributorService.deleteDistributor(partyId);

        GlobalResponse<Void> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(
                massagesUtil.languageProcess("global.success.message", null)
        );

        return ResponseEntity.ok(response);
    }
}

