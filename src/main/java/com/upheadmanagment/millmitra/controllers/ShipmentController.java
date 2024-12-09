/*
 *
 *  * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  * including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.controllers;

import com.upheadmanagment.millmitra.dto.GlobalResponse;
import com.upheadmanagment.millmitra.dto.ShipmentDTO;
import com.upheadmanagment.millmitra.dto.ShipmentRequestDTO;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.exception.MissingHeaderException;
import com.upheadmanagment.millmitra.service.ShipmentService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/v1/mill-mitra/shipment")
@Tag(name = "Shipment APIs")
public class ShipmentController {

    @Autowired
    private ShipmentService shipmentService;
    @Autowired
    private MassagesUtil massagesUtil;

    @PostMapping("/create")
    public ResponseEntity<GlobalResponse<Object>> createShipment(@ModelAttribute ShipmentRequestDTO requestDTO) throws AppException, InvalidArgumentException, MissingRequestHeaderException, MissingHeaderException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        ShipmentDTO shipmentResponse = shipmentService.saveShipment(requestDTO);
        response.setData(shipmentResponse);
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }
}
