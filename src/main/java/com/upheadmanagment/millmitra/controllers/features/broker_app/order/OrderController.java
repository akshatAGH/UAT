/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.features.broker_app.order;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.features.broker_app.request.order.OrderRequest;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.order.InvoiceBaseInfo;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.order.OrderResponse;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.service.features.broker_app.order.OrderService;
import com.upheadmanagment.millmitra.telemetry.annotation.TrackFeature;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping(BaseController.BASE_URL_FEATURE + "/order")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;
    private final MassagesUtil massagesUtil;

    @PostMapping("/create")
    @TrackFeature("ORDER_CREATE")
    public ResponseEntity<GlobalResponse<OrderResponse>> createOrder(@RequestBody OrderRequest request) {
        GlobalResponse<OrderResponse> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(orderService.createOrder(request));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/update")
    @TrackFeature("ORDER_UPDATE")
    public ResponseEntity<GlobalResponse<OrderResponse>> updateOrder(@RequestBody OrderRequest request) throws EntityNotFoundException {
        GlobalResponse<OrderResponse> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(orderService.updateOrder(request));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/get-by-id")
    public ResponseEntity<GlobalResponse<OrderResponse>> getOrderById(@RequestParam(name = "id") Long id) throws EntityNotFoundException {
        GlobalResponse<OrderResponse> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(orderService.getOrderById(id));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/get-all")
    public ResponseEntity<GlobalResponse<List<OrderResponse>>> getAllOrders(
            @RequestParam(name = "userId", required = false) Long userId,
            @RequestParam(name = "distributorId", required = false) Long distributorId,
            @RequestParam(name = "retailerId", required = false) Long retailerId,
            @RequestParam(name = "visitId", required = false) Long visitId,
            @RequestParam(name = "date", required = false) LocalDate date,
            @RequestParam(name = "fromDate", required = false) LocalDateTime fromDate,
            @RequestParam(name = "toDate", required = false) LocalDateTime toDate,
            // Backward-compat: some clients send `request-date` instead of `fromDate`/`date`.
            @RequestParam(name = "request-date", required = false) LocalDateTime requestDate) {
        GlobalResponse<List<OrderResponse>> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        LocalDateTime effectiveFromDate = fromDate != null ? fromDate : requestDate;
        response.setData(orderService.getAllOrders(userId, distributorId, retailerId, visitId, date, effectiveFromDate, toDate));
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/delete")
    public ResponseEntity<GlobalResponse<Void>> deleteOrder(@RequestParam(name = "id") Long id) throws EntityNotFoundException {
        GlobalResponse<Void> response = new GlobalResponse<>();
        orderService.deleteOrder(id);
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/default-info")
    public ResponseEntity<GlobalResponse<List<OrderResponse.CategorySummaryResponse>>> getDefaultInfo() {
        GlobalResponse<List<OrderResponse.CategorySummaryResponse>> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(orderService.getDefaultInfo());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/invoice-base-info")
    public ResponseEntity<GlobalResponse<List<InvoiceBaseInfo>>> getInvoiceBaseInfo(
            @RequestParam(name = "fromDate") LocalDateTime fromDate,
            @RequestParam(name = "toDate") LocalDateTime toDate) {
        GlobalResponse<List<InvoiceBaseInfo>> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(orderService.getInvoiceBaseInfo(fromDate, toDate));
        return ResponseEntity.ok(response);
    }
}




