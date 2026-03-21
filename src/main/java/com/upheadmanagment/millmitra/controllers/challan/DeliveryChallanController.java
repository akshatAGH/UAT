/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.challan;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.challan.DeliveryChallanDTO;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.service.challan.DeliveryChallanService;
import com.upheadmanagment.millmitra.telemetry.annotation.TrackFeature;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping(BaseController.V2_BASE_URL + "/challan")
@RequiredArgsConstructor
public class DeliveryChallanController {

    private final DeliveryChallanService deliveryChallanService;
    private final MassagesUtil massagesUtil;

    @PostMapping
    @TrackFeature("DELIVERY_CHALLAN_CREATE")
    public ResponseEntity<Object> createChallan(@RequestBody DeliveryChallanDTO dto) {
        return ResponseEntity.ok(
                GlobalResponse.of(
                        HttpStatus.OK.value(),
                        deliveryChallanService.createChallan(dto),
                        massagesUtil.languageProcess("global.success.message", null)
                )
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<Object> getChallan(@PathVariable Long id) throws EntityNotFoundException {
        return ResponseEntity.ok(
                GlobalResponse.of(
                        HttpStatus.OK.value(),
                        deliveryChallanService.getChallan(id),
                        massagesUtil.languageProcess("global.success.message", null)
                )
        );
    }

    @GetMapping("/all")
    public ResponseEntity<Object> getAllChallan(
            @RequestParam("requestDate") LocalDateTime localDateTime,
            @RequestParam(value = "search", required = false) String query) {
        return ResponseEntity.ok(
                GlobalResponse.of(
                        HttpStatus.OK.value(),
                        deliveryChallanService.getAllChallans(localDateTime, query),
                        massagesUtil.languageProcess("global.success.message", null)
                )
        );
    }

    @PostMapping("/{id}/notify")
    public ResponseEntity<Object> notifyDispatcher(@PathVariable Long id) throws EntityNotFoundException {
        return ResponseEntity.ok(
                GlobalResponse.of(
                        HttpStatus.OK.value(),
                        deliveryChallanService.notifyDispatcher(id),
                        massagesUtil.languageProcess("global.success.message", null)
                )
        );
    }
}
