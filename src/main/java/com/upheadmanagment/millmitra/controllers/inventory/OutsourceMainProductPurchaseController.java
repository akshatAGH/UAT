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
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * OutsourceMainProductPurchaseController
 *
 * <p>REST API for recording inward purchase of outsourced products
 * (e.g. dalia, pasta, poha) into the outsource stock ledger
 * ({@link com.upheadmanagment.millmitra.entity.inventory.RepackagingSourceStockStatement}).
 *
 * <p>Base URL: {@code /api/v1/mill-mitra/outsource-purchase}
 *
 * @author SUNIT MAL
 * @since 05-05-26
 */
@Slf4j
@RestController
@RequestMapping(BaseController.BASE_URL + "/outsource-purchase")
@RequiredArgsConstructor
public class OutsourceMainProductPurchaseController implements BaseController {

    private final OutsourceProductStockService outsourceProductStockService;
    private final MassagesUtil massagesUtil;

    /**
     * Records an inward purchase quantity for an outsourced product.
     *
     * <p>Increments the {@code purchase} field of the stock statement for the given
     * {@code outsourceMainProductId} on the specified date, increasing the closing balance.
     *
     * <p>If no stock-statement row exists for the given date, one is lazily created by
     * carrying forward the latest available closing balance.
     *
     * @param outsourceMainProductId ID of the outsource product receiving the inward stock
     * @param quantity               quantity received (must be &gt; 0)
     * @param dateTime               event date/time (optional; defaults to current timestamp when absent)
     * @return {@code GlobalResponse<RepackagingSourceStockStatementDTO>} – HTTP 201
     * @throws EntityNotFoundException if the outsource product does not exist or is soft-deleted
     * @apiNote {@code POST /api/v1/mill-mitra/outsource-purchase/record-inward}
     * @author SUNIT MAL
     * @since 05-05-26
     */
    @PostMapping("/record-inward")
    public ResponseEntity<Object> recordInward(
            @RequestParam Long outsourceMainProductId,
            @RequestParam BigDecimal quantity,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dateTime)
            throws EntityNotFoundException {

        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(outsourceProductStockService.updatePurchaseInward(
                outsourceMainProductId,
                quantity,
                dateTime != null ? dateTime : LocalDateTime.now()
        ));
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }
}

