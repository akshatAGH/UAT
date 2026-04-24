/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.production;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.inventory.record.InventoryRequestBody;
import com.upheadmanagment.millmitra.dto.request_response.production.record.ConsumptionContain;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.inventory.InventoryActionService;
import com.upheadmanagment.millmitra.service.production.ConsumptionServe;
import com.upheadmanagment.millmitra.telemetry.annotation.TrackFeature;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(BaseController.BASE_URL + "/consumption-report")
public class ConsumptionController {
    @Autowired
    private ConsumptionServe consumptionServe;
    @Autowired
    private InventoryActionService inventoryActionService;
    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Retrieves the consumption report.
     *
     * @return a ResponseEntity containing a GlobalResponse with the consumption report data
     * @implNote This endpoint retrieves the consumption report.
     * @apiNote {@code GET /api/v1/mill-mitra/consumption-report/get-report}
     * @author SUNIT MAL
     * @since 24-10-23
     */
    @GetMapping("/get-report")
    public ResponseEntity<Object> getReport() {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(consumptionServe.getConsumptionReport());
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Creates a new consumption record.
     *
     * @param productId the ID of the product for which the consumption is being created
     * @param consumptionContain the details of the consumption to be created
     * @return a ResponseEntity containing a GlobalResponse with the created consumption data
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @implNote This endpoint allows the creation of a new consumption record.
     * @apiNote {@code POST /api/v1/mill-mitra/consumption-report/create?productId={productId}}
     * @author SUNIT MAL
     * @since 24-10-23
     */
    @PostMapping("/create")
    @TrackFeature("CONSUMPTION_CREATE")
    public ResponseEntity<Object> createConsumption(@RequestParam(name = "productId") Long productId, @RequestBody ConsumptionContain consumptionContain) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(consumptionServe.createConsumption(productId, consumptionContain));
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /**
     * Creates inventory usage entry from Production module.
     * Reuses inventory-actions consumption flow so it appears in admin daily consumption reports.
     *
     * @apiNote {@code POST /api/v1/mill-mitra/consumption-report/create-inventory-usage}
     */
    @PostMapping("/create-inventory-usage")
    @TrackFeature("INVENTORY_CONSUMPTION_UPDATE")
    public ResponseEntity<Object> createInventoryUsage(@RequestBody InventoryRequestBody requestBody) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(inventoryActionService.inventoryConsumptionRequest(
                requestBody.inventoryRequestDTO(),
                requestBody.purpose(),
                requestBody.employeeName(),
                requestBody.department()
        ));
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

}
