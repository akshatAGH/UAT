/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.features.contactmanagement;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.PartyDto;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.service.features.contactmanagement.RetailerService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * RetailerController - Controller for managing retailer related operations.
 *
 * @implNote Retailer entity uses Party ID as primary key (shared primary key mapping)
 * @since 17-12-25
 */
@RestController
@RequestMapping(BaseController.BASE_URL_FEATURE + "/retailers")
@RequiredArgsConstructor
public class RetailerController implements BaseController {

    private final RetailerService retailerService;
    private final MassagesUtil massagesUtil;

    /**
     * createRetailer - Creates a retailer using Party ID.
     *
     * @param partyId ID of the party to be converted into retailer
     * @return ResponseEntity with success message
     */
    @PostMapping("/create")
    public ResponseEntity<GlobalResponse<PartyDto>> createRetailer(@RequestParam("partyId") Long partyId, @RequestParam("millId") Long millId) {
        GlobalResponse<PartyDto> response = new GlobalResponse<>();
        response.setData(retailerService.createRetailer(partyId, millId));
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(
                massagesUtil.languageProcess("global.success.message", null)
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * getAllRetailers - Fetches all retailers.
     *
     * @return ResponseEntity containing list of retailers
     */
    @GetMapping("/get")
    public ResponseEntity<Object> getAllRetailers(
            @RequestParam(name = "page", defaultValue = "0", required = false) int page,
            @RequestParam(name = "size", defaultValue = "10", required = false) int size,
            @RequestParam(name = "millId", required = false) Long millId
    ) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(
                massagesUtil.languageProcess("global.success.message", null)
        );
        response.setData(retailerService.getAllRetailers(page, size, millId));

        return ResponseEntity.ok(response);
    }

    /**
     * deleteRetailer - Deletes retailer by Party ID.
     *
     * @param partyId Party ID / Retailer ID
     * @return ResponseEntity with success message
     */
    @DeleteMapping("/delete")
    public ResponseEntity<GlobalResponse<Void>> deleteRetailer(@RequestParam("partyId") Long partyId, @RequestParam("millId") Long millId) throws AppException {
        retailerService.deleteRetailer(partyId, millId);
        GlobalResponse<Void> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(
                massagesUtil.languageProcess("global.success.message", null)
        );
        return ResponseEntity.ok(response);
    }
}
