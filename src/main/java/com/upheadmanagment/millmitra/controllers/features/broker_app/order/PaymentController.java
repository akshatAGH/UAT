/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.features.broker_app.order;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.features.broker_app.request.order.PaymentRequest;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.order.PaymentResponse;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.features.broker_app.order.PaymentService;
import com.upheadmanagment.millmitra.telemetry.annotation.TrackFeature;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(BaseController.BASE_URL_FEATURE + "/payment")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;
    private final MassagesUtil massagesUtil;

    @PostMapping("/create")
    @TrackFeature("PAYMENT_CREATE")
    public ResponseEntity<GlobalResponse<PaymentResponse>> createPayment(@RequestBody PaymentRequest request) throws AppException, InvalidArgumentException {
        GlobalResponse<PaymentResponse> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(paymentService.createPayment(request));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/update")
    @TrackFeature("PAYMENT_UPDATE")
    public ResponseEntity<GlobalResponse<PaymentResponse>> updatePayment(@RequestBody PaymentRequest request) throws EntityNotFoundException {
        GlobalResponse<PaymentResponse> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(paymentService.updatePayment(request));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/get-by-id")
    public ResponseEntity<GlobalResponse<PaymentResponse>> getPaymentById(@RequestParam(name = "id") Long id) throws EntityNotFoundException {
        GlobalResponse<PaymentResponse> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(paymentService.getPaymentById(id));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/get-all")
    public ResponseEntity<GlobalResponse<List<PaymentResponse>>> getAllPayments() {
        GlobalResponse<List<PaymentResponse>> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(paymentService.getAllPayments());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/get-by-orderId")
    public ResponseEntity<GlobalResponse<List<PaymentResponse>>> getPaymentsByOrderId(@RequestParam(name = "orderId") Long orderId) {
        GlobalResponse<List<PaymentResponse>> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(paymentService.getPaymentsByOrderId(orderId));
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/delete")
    public ResponseEntity<GlobalResponse<Void>> deletePayment(@RequestParam(name = "id") Long id) throws EntityNotFoundException {
        GlobalResponse<Void> response = new GlobalResponse<>();
        paymentService.deletePayment(id);
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }
}



