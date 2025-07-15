/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers;

import com.fasterxml.jackson.databind.JsonNode;
import com.upheadmanagment.millmitra.annotation.LogApiRequest;
import com.upheadmanagment.millmitra.dto.GlobalResponse;
import com.upheadmanagment.millmitra.dto.tally.TallyPurchaseVoucher;
import com.upheadmanagment.millmitra.dto.tally.TallySalesRequest;
import com.upheadmanagment.millmitra.service.tally.TallyService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.List;
import java.util.Objects;


/**
 * Controller class for Tally operations.
 * This class handles HTTP requests related to Tally software.
 * It is responsible for defining endpoints and processing requests.
 */
@RestController
@Slf4j
@RequestMapping("/api/v1/mill-mitra/tally")
public class TallyController {

    @Autowired
    private TallyService tallyService;

    /**
     * Endpoint sends a purchase voucher to tally.
     * This endpoint returns a GlobalResponse indicating the success of sending tally voucher information.
     *
     * @return GlobalResponse indicating the success of sending tally voucher information.
     */
    @PostMapping("/voucher-up")
    public GlobalResponse<Object> purchaseVoucherUp(@RequestBody List<TallyPurchaseVoucher> vouchers) {
        return GlobalResponse.of(200, tallyService.tallyPurchaseVoucherUp(vouchers), "Tally Voucher up successfully");
    }

    @GetMapping("/ledger")
    public ResponseEntity<Object> getTallyVouchersForPurchase() {
        JsonNode response = tallyService.tallyLedgerCollectForPurchase();
        if (Objects.nonNull(response)) {
            return ResponseEntity.ok(response);
        } else {
            return new ResponseEntity<>(GlobalResponse.of(200, null, "Tally Voucher not fount"), HttpStatus.OK);
        }
    }

    @GetMapping("/ledger-sales")
    public ResponseEntity<Object> getTallyVouchersForSales() {
        JsonNode response = tallyService.tallyLedgerCollectForSales();
        if (Objects.nonNull(response)) {
            return ResponseEntity.ok(response);
        } else {
            return new ResponseEntity<>(GlobalResponse.of(200, null, "Tally Voucher not fount"), HttpStatus.OK);
        }
    }

    @LogApiRequest(type = "Get Tally feedback")
    @GetMapping("/feedBack")
    public GlobalResponse<Object> purchaseFeedbackCollect(@RequestParam("status") boolean status, @RequestParam(name = "inboundId") Long inboundId) {
        if (Objects.nonNull(inboundId)) {
            tallyService.tallyPurchaseFeedbackCollect(inboundId, status);
        }
        return GlobalResponse.of(200, Collections.emptyMap(), "Tally Voucher up successfully");
    }

    /**
     * Endpoint sends a Sales voucher to tally.
     * This endpoint returns a GlobalResponse indicating the success of sending tally voucher information.
     *
     * @return GlobalResponse indicating the success of sending tally voucher information.
     */
    @PostMapping("/sales/voucher-up")
    public GlobalResponse<Object> salesVoucherUp(@RequestBody List<TallySalesRequest> vouchers) {
        return GlobalResponse.of(200, tallyService.tallySalesVoucherUp(vouchers), "Tally Voucher up successfully");
    }
    
}
