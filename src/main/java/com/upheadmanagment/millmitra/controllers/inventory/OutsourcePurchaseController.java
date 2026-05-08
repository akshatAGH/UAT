/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.inventory;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.service.inventory.OutsourceProductStockService;
import com.upheadmanagment.millmitra.telemetry.annotation.TrackFeature;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@RestController
@RequiredArgsConstructor
@RequestMapping(BaseController.BASE_URL + "/outsource-purchase")
public class OutsourcePurchaseController {

    private final OutsourceProductStockService outsourceProductStockService;
    private final MassagesUtil massagesUtil;

    @PostMapping("/record-inward")
    @TrackFeature("OUTSOURCE_PURCHASE_RECORD_INWARD")
    public ResponseEntity<Object> updatePurchaseInward(
            @RequestParam Long outsourceMainProductId,
            @RequestParam BigDecimal quantity,
            @RequestParam(value = "dateTime", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dateTime
    ) throws EntityNotFoundException {

        LocalDateTime eventTime = (dateTime != null) ? dateTime : LocalDateTime.now();

        return ResponseEntity.ok(
                GlobalResponse.of(
                        HttpStatus.OK.value(),
                        outsourceProductStockService.updatePurchaseInward(outsourceMainProductId, quantity, eventTime),
                        massagesUtil.languageProcess("global.success.message", null)
                )
        );
    }
}

