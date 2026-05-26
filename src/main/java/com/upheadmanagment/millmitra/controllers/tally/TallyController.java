/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.tally;

import com.fasterxml.jackson.databind.JsonNode;
import com.upheadmanagment.millmitra.annotation.LogApiRequest;
import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.tally.TallyPurchaseVoucher;
import com.upheadmanagment.millmitra.dto.request_response.tally.TallySalesRequest;
import com.upheadmanagment.millmitra.service.tally.TallyService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import org.springframework.format.annotation.DateTimeFormat;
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
@RequestMapping(BaseController.BASE_URL + "/tally")
public class TallyController {

    @Autowired
    private TallyService tallyService;

    /**
     * Uploads a list of purchase vouchers to Tally.
     *
     * @param vouchers the list of TallyPurchaseVoucher objects to be uploaded
     * @return GlobalResponse containing the result of the upload operation
     * @implNote This endpoint allows uploading purchase vouchers to Tally.
     * @apiNote {@code POST /api/v1/mill-mitra/tally/voucher-up}
     * @author SUNIT MAL
     * @since 24-06-25
     */
    @PostMapping("/voucher-up")
    public GlobalResponse<Object> purchaseVoucherUp(@RequestBody List<TallyPurchaseVoucher> vouchers) {
        return GlobalResponse.of(200, tallyService.tallyPurchaseVoucherUp(vouchers), "Tally Voucher up successfully");
    }

    /**
     * Retrieves Tally vouchers for purchase.
     *
     * @return ResponseEntity containing the Tally vouchers for purchase
     * @implNote This endpoint fetches Tally vouchers related to purchases.
     * @apiNote {@code GET /api/v1/mill-mitra/tally/ledger}
     * @author SUNIT MAL
     * @since 24-06-25
     */
    @GetMapping("/ledger")
    public ResponseEntity<Object> getTallyVouchersForPurchase() {
        JsonNode response = tallyService.tallyLedgerCollectForPurchase();
        if (Objects.nonNull(response)) {
            return ResponseEntity.ok(response);
        } else {
            return new ResponseEntity<>(GlobalResponse.of(200, null, "Tally Voucher not fount"), HttpStatus.OK);
        }
    }

    /**
     * Retrieves Tally vouchers for sales.
     *
     * @return ResponseEntity containing the Tally vouchers for sales
     * @implNote This endpoint fetches Tally vouchers related to sales.
     * @apiNote {@code GET /api/v1/mill-mitra/tally/ledger-sales}
     * @author SUNIT MAL
     * @since 24-06-25
     */
    @GetMapping("/ledger-sales")
    public ResponseEntity<Object> getTallyVouchersForSales() {
        JsonNode response = tallyService.tallyLedgerCollectForSales();
        if (Objects.nonNull(response)) {
            return ResponseEntity.ok(response);
        } else {
            return new ResponseEntity<>(GlobalResponse.of(200, null, "Tally Voucher not fount"), HttpStatus.OK);
        }
    }

    /**
     * Collects feedback for a purchase in Tally.
     * This endpoint updates the status of a purchase feedback in Tally.
     *
     * @param status    the status of the feedback (true for success, false for failure)
     * @param inboundId the ID of the inbound record to update
     * @return GlobalResponse indicating the success of the operation
     * @implNote This endpoint collects feedback for a purchase in Tally.
     * @apiNote {@code GET /api/v1/mill-mitra/tally/feedBack}
     * @author SUNIT MAL
     * @since 24-06-25
     */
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

    /**
     * Returns a preview list of {@link TallySalesRequest} objects for the given date.
     * No authentication is required for this endpoint.
     *
     * @param date any timestamp on the target day – time component is ignored
     * @return list of TallySalesRequest grouped as Invoice / Bill-of-Supply entries
     * @apiNote {@code GET /api/v1/mill-mitra/tally/sales/voucher-up/preview?date=2026-03-23T00:00:00}
     */
    @GetMapping("/sales/voucher-up/preview")
    public GlobalResponse<Object> previewSalesVoucher(
            @RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        LocalDateTime dt = date != null ? date.atStartOfDay() : null;
        return GlobalResponse.of(200, tallyService.getSalesVoucherPreview(dt),
                "Sales voucher preview fetched successfully");
    }
}
