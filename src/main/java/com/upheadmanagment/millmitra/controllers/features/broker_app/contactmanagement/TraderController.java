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
import com.upheadmanagment.millmitra.service.features.broker_app.contactmanagement.TraderService;
import com.upheadmanagment.millmitra.telemetry.annotation.TrackFeature;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * TraderController - Controller for managing trader related operations.
 *
 * @implNote Trader entity uses Party ID as primary key (shared primary key mapping)
 * @since 17-12-25
 */
@RestController
@RequestMapping(BaseController.BASE_URL_FEATURE + "/traders")
@RequiredArgsConstructor
public class TraderController implements BaseController {

    private final TraderService traderService;
    private final MassagesUtil massagesUtil;

    /**
     * createTrader- Creates a Trader using Customer ID.
     *
     * @param customerId ID of the customer to be converted into Trader
     * @return ResponseEntity with success message
     */
    @PostMapping("/create")
    @TrackFeature("TRADER_CREATE")
    public ResponseEntity<GlobalResponse<CustomerDto>> createTrader(@RequestParam("partyId") Long customerId) {
        GlobalResponse<CustomerDto> response = new GlobalResponse<>();
        response.setData(traderService.createTrader(customerId));
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(
                massagesUtil.languageProcess("global.success.message", null)
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * getAllTrader - Fetches all traders.
     *
     * @return ResponseEntity containing list of traders
     */
    @GetMapping("/get") // TODO : ADMIN USE
    public ResponseEntity<Object> getAllTrader(
            @RequestParam(name = "page", defaultValue = "0", required = false) int page,
            @RequestParam(name = "size", defaultValue = "10", required = false) int size,
            @RequestParam(name = "search", required = false) String search
    ) throws AppException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(traderService.getAllTraders(page, size, search));
        return ResponseEntity.ok(response);
    }

    /**
     * deleteTrader - Deletes trader by Customer ID.
     *
     * @param customerId Customer ID / Trader ID
     * @return ResponseEntity with success message
     */
    @DeleteMapping("/delete")
    public ResponseEntity<GlobalResponse<CustomerDto>> deleteTrader(@RequestParam("partyId") Long customerId) {
        GlobalResponse<CustomerDto> response = new GlobalResponse<>();
        response.setData(traderService.deleteTrader(customerId));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(
                massagesUtil.languageProcess("global.success.message", null)
        );
        return ResponseEntity.ok(response);
    }

    /**
     * assignSalesManager - Assigns a single sales manager to a trader.
     *
     * @param traderId       Trader ID
     * @param salesManagerId Sales Manager ID
     * @return ResponseEntity with updated trader
     */
    @PostMapping("/{traderId}/sales-manager/{salesManagerId}")
    @TrackFeature("TRADER_ASSIGN_SALES_MANAGER")
    public ResponseEntity<GlobalResponse<CustomerDto>> assignSalesManager(
            @PathVariable Long traderId,
            @PathVariable Long salesManagerId) {
        GlobalResponse<CustomerDto> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(traderService.assignSalesManager(traderId, salesManagerId));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    /**
     * assignMultipleSalesManagers - Assigns multiple sales managers to a trader.
     *
     * @param traderId        Trader ID
     * @param salesManagerIds List of Sales Manager IDs
     * @return ResponseEntity with updated trader
     */
    @PostMapping("/{traderId}/sales-managers")
    @TrackFeature("TRADER_ASSIGN_SALES_MANAGERS") // TODO : ADMIN USE
    public ResponseEntity<GlobalResponse<CustomerDto>> assignMultipleSalesManagers(
            @PathVariable Long traderId,
            @RequestBody List<Long> salesManagerIds) {
        GlobalResponse<CustomerDto> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(traderService.assignMultipleSalesManagers(traderId, salesManagerIds));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    /**
     * unassignSalesManager - Removes a sales manager from a trader.
     *
     * @param traderId       Trader ID
     * @param salesManagerId Sales Manager ID
     * @return ResponseEntity with updated trader
     */
    @DeleteMapping("/{traderId}/sales-manager/{salesManagerId}")
    public ResponseEntity<GlobalResponse<CustomerDto>> unassignSalesManager(
            @PathVariable Long traderId,
            @PathVariable Long salesManagerId) {
        GlobalResponse<CustomerDto> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(traderService.unassignSalesManager(traderId, salesManagerId));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    /**
     * updateSalesManagers - Updates the complete list of sales managers for a trader.
     *
     * @param traderId        Trader ID
     * @param salesManagerIds New list of Sales Manager IDs
     * @return ResponseEntity with updated trader
     */
    @PutMapping("/{traderId}/sales-managers")
    @TrackFeature("TRADER_UPDATE_SALES_MANAGERS")
    public ResponseEntity<GlobalResponse<CustomerDto>> updateSalesManagers(
            @PathVariable Long traderId,
            @RequestBody List<Long> salesManagerIds) {
        GlobalResponse<CustomerDto> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(traderService.updateSalesManagers(traderId, salesManagerIds));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }
}
