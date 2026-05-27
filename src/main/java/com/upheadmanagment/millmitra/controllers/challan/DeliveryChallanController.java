/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.challan;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.challan.BatchUpdateChallanItemUnitPriceRequest;
import com.upheadmanagment.millmitra.dto.request_response.challan.DeliveryChallanDTO;
import com.upheadmanagment.millmitra.dto.request_response.challan.UpdateChallanItemRequest;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.challan.DeliveryChallanService;
import com.upheadmanagment.millmitra.telemetry.annotation.TrackFeature;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Slf4j
@RestController
@RequestMapping(BaseController.V2_BASE_URL + "/challan")
@RequiredArgsConstructor
public class DeliveryChallanController {

    private final DeliveryChallanService deliveryChallanService;
    private final MassagesUtil massagesUtil;

    @PostMapping
    @TrackFeature("DELIVERY_CHALLAN_CREATE") // TODO : ADMIN USE
    public ResponseEntity<Object> createChallan(@RequestBody DeliveryChallanDTO dto) throws InvalidArgumentException {
        return ResponseEntity.ok(
                GlobalResponse.of(
                        HttpStatus.OK.value(),
                        deliveryChallanService.createChallan(dto),
                        massagesUtil.languageProcess("global.success.message", null)
                )
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<Object> getChallan(
            @PathVariable Long id,
            @RequestParam(value = "bagOnly", required = false, defaultValue = "false") boolean bagOnly
    ) throws EntityNotFoundException {
        return ResponseEntity.ok(
                GlobalResponse.of(
                        HttpStatus.OK.value(),
                        deliveryChallanService.getChallan(id, bagOnly),
                        massagesUtil.languageProcess("global.success.message", null)
                )
        );
    }

    @GetMapping("/all") // TODO : ADMIN USE
    public ResponseEntity<Object> getAllChallan(
            @RequestParam(value = "requestDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime requestDate,
            @RequestParam(value = "fromDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fromDate,
            @RequestParam(value = "toDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime toDate,
            @RequestParam(value = "search", required = false) String query,
            @RequestParam(value = "bagOnly", required = false, defaultValue = "false") boolean bagOnly,
            @RequestParam(value = "saudaId", required = false) String saudaId,
            @RequestParam(value = "poId", required = false) Long poId,
            @RequestParam(value = "excludePushed", required = false, defaultValue = "false") boolean excludePushed) {
        return ResponseEntity.ok(
                GlobalResponse.of(
                        HttpStatus.OK.value(),
                        deliveryChallanService.getAllChallans(requestDate, fromDate, toDate, query, bagOnly, saudaId, poId, excludePushed),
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

    @PutMapping("/{id}/cancel")
    @TrackFeature("DELIVERY_CHALLAN_CANCEL")
    public ResponseEntity<Object> cancelChallan(@PathVariable Long id) throws EntityNotFoundException, InvalidArgumentException {
        return ResponseEntity.ok(
                GlobalResponse.of(
                        HttpStatus.OK.value(),
                        deliveryChallanService.cancelChallan(id),
                        massagesUtil.languageProcess("global.success.message", null)
                )
        );
    }

    @PutMapping("/{challanId}/items/{itemId}")
    @TrackFeature("DELIVERY_CHALLAN_ITEM_EDIT")
    public ResponseEntity<Object> updateChallanItem(
            @PathVariable Long challanId,
            @PathVariable Long itemId,
            @RequestBody UpdateChallanItemRequest request
    ) throws EntityNotFoundException, InvalidArgumentException {
        return ResponseEntity.ok(
                GlobalResponse.of(
                        HttpStatus.OK.value(),
                        deliveryChallanService.updateChallanItem(challanId, itemId, request),
                        massagesUtil.languageProcess("global.success.message", null)
                )
        );
    }

    @PutMapping("/{challanId}/items/{itemId}/remove")
    @TrackFeature("DELIVERY_CHALLAN_ITEM_REMOVE")
    public ResponseEntity<Object> removeChallanItem(
            @PathVariable Long challanId,
            @PathVariable Long itemId
    ) throws EntityNotFoundException {
        return ResponseEntity.ok(
                GlobalResponse.of(
                        HttpStatus.OK.value(),
                        deliveryChallanService.removeChallanItem(challanId, itemId),
                        massagesUtil.languageProcess("global.success.message", null)
                )
        );
    }

    @PutMapping("/{challanId}/items/batch-update-prices")
    @TrackFeature("DELIVERY_CHALLAN_BATCH_UPDATE_PRICES")
    public ResponseEntity<Object> batchUpdateChallanItemUnitPrices(
            @PathVariable Long challanId,
            @RequestBody BatchUpdateChallanItemUnitPriceRequest request
    ) throws EntityNotFoundException {
        return ResponseEntity.ok(
                GlobalResponse.of(
                        HttpStatus.OK.value(),
                        deliveryChallanService.batchUpdateChallanItemUnitPrice(challanId, request),
                        massagesUtil.languageProcess("global.success.message", null)
                )
        );
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> exportChallans(
            @RequestParam("requestDate") LocalDateTime requestDate) {
        try {
            byte[] excelBytes = deliveryChallanService.exportChallansToExcel(requestDate);
            String filename = "delivery-challans-"
                    + requestDate.toLocalDate().format(DateTimeFormatter.ofPattern("dd-MM-yyyy"))
                    + ".xlsx";
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.parseMediaType(
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
            headers.setContentDispositionFormData("attachment", filename);
            return ResponseEntity.ok()
                    .headers(headers)
                    .body(excelBytes);
        } catch (IOException e) {
            log.error("Failed to export delivery challans to Excel", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
        }
    }
}