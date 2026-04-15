/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.inward;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.inward.ShipmentDTO;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.inward.ShipmentService;
import com.upheadmanagment.millmitra.telemetry.annotation.TrackFeature;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping(BaseController.BASE_URL + "/shipment")
public class ShipmentController {

    @Autowired
    private ShipmentService shipmentService;
    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Creates a new shipment.
     *
     * @param requestDTO the DTO containing details of the shipment to be created
     * @return ResponseEntity containing a GlobalResponse with the created ShipmentDTO details
     * @throws AppException             if an application-specific error occurs
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @implNote This endpoint allows the creation of a new shipment.
     * @apiNote {@code POST /api/v1/mill-mitra/shipment/create}
     * @author SUNIT MAL
     * @since 24-06-25
     */
    @TrackFeature("PERFORM_TRUCK_ENTRY")
    @PostMapping("/create") // TODO: APP USE
    public ResponseEntity<Object> createShipment(@RequestBody ShipmentDTO requestDTO) throws AppException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        ShipmentDTO shipmentResponse = shipmentService.saveShipment(requestDTO);
        response.setData(shipmentResponse);
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }
}
