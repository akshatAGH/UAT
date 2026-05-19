/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.features.broker_app.open_sauda;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.features.broker_app.request.open_sauda.EditOpenSaudaRequest;
import com.upheadmanagment.millmitra.dto.features.broker_app.request.open_sauda.OpenSaudaRequest;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.dispatch.DispatchDeliveryDTO;
import com.upheadmanagment.millmitra.dto.request_response.sauda.record.DirectProductRequest;
import com.upheadmanagment.millmitra.dto.request_response.sauda.sales.UpdateSaudaProductRequest;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.ExecutionNotAllowException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.features.broker_app.open_sauda.OpenSaudaService;
import com.upheadmanagment.millmitra.telemetry.annotation.TrackFeature;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping(BaseController.BASE_URL_FEATURE + "/open-sauda")
@RequiredArgsConstructor
public class OpenSaudaController {

    private final OpenSaudaService openSaudaService;
    private final MassagesUtil massagesUtil;

    @PostMapping("/standard-loan") // TODO: APP USE
    @TrackFeature("OPEN_SAUDA_STANDARD_LOAN")
    public ResponseEntity<Object> standardLoanSauda(@RequestBody OpenSaudaRequest openSaudaRequest) {
        return ResponseEntity.ok(
                GlobalResponse.of(
                        HttpStatus.OK.value(),
                        openSaudaService.standardLoanSauda(openSaudaRequest),
                        massagesUtil.languageProcess("global.success.message", null)
                )
        );
    }

    @PostMapping("/dispatch") // TODO: APP USE
    @TrackFeature("OPEN_SAUDA_DISPATCH")
    public ResponseEntity<Object> dispatch(@RequestBody DispatchDeliveryDTO dispatchDeliveryDTO) throws AppException, InvalidArgumentException {
        return ResponseEntity.ok(
                GlobalResponse.of(
                        HttpStatus.OK.value(),
                        openSaudaService.dispatch(dispatchDeliveryDTO),
                        massagesUtil.languageProcess("global.success.message", null)
                )
        );
    }

    /**
     * Full header-level edit of an Open Sales Sauda.
     *
     * <p>Updates any combination of party details, logistical fields, PO identification,
     * billing amounts and the open-sauda total-quantity ceiling in a single request.
     * Only non-{@code null} fields are applied; omitting a field keeps the existing value.
     *
     * @param id      path variable – the {@code PurchaseOrderInformation} entity ID
     * @param request JSON body containing the fields to update (all optional)
     * @return ResponseEntity containing a {@link GlobalResponse} with the updated
     *         {@link com.upheadmanagment.millmitra.dto.request_response.sauda.sales.PurchaseOrderInformationDTO}
     * @throws EntityNotFoundException if no active record exists for the given {@code id}
     * @apiNote {@code PUT /api/v2/mill-mitra/features/open-sauda/{id}/edit}
     * @author SUNIT MAL
     * @since 14-05-26
     */
    @TrackFeature("OPEN_SAUDA_EDIT")
    @PutMapping("/{id}/edit") // TODO: APP USE
    public ResponseEntity<Object> editOpenSauda(
            @PathVariable("id") Long id,
            @RequestBody EditOpenSaudaRequest request) throws EntityNotFoundException, InvalidArgumentException, ExecutionNotAllowException {
        return ResponseEntity.ok(
                GlobalResponse.of(
                        HttpStatus.OK.value(),
                        openSaudaService.editOpenSauda(id, request),
                        massagesUtil.languageProcess("global.success.message", null)
                )
        );
    }

    /**
     * Appends a new product line to an existing Open Sales Sauda.
     *
     * <p>Pricing defaults (Ex-Mill unit price) and freight zeroing (EX_MILL delivery type)
     * follow the same rules as the original sauda creation.
     *
     * @param id      path variable – the {@code PurchaseOrderInformation} entity ID
     * @param product JSON body – product ID, quantity (bag or quintal), unit price,
     *                freight and additional charge
     * @return ResponseEntity containing a {@link GlobalResponse} with the updated DTO
     *         including the newly added product line
     * @throws EntityNotFoundException  if no active record exists for the given {@code id}
     * @apiNote {@code POST /api/v2/mill-mitra/features/open-sauda/{id}/products/add}
     * @author SUNIT MAL
     * @since 14-05-26
     */
    @TrackFeature("OPEN_SAUDA_PRODUCT_ADD")
    @PostMapping("/{id}/products/add") // TODO: APP USE
    public ResponseEntity<Object> addSaudaProduct(
            @PathVariable("id") Long id,
            @RequestBody DirectProductRequest product) throws EntityNotFoundException, InvalidArgumentException, ExecutionNotAllowException {
        return ResponseEntity.ok(
                GlobalResponse.of(
                        HttpStatus.OK.value(),
                        openSaudaService.addSaudaProduct(id, product),
                        massagesUtil.languageProcess("global.success.message", null)
                )
        );
    }

    @TrackFeature("OPEN_SAUDA_PRODUCT_EDIT")
    @PutMapping("/{id}/products/{saudaItemId}/edit")
    public ResponseEntity<Object> updateSaudaProduct(
            @PathVariable("id") Long purchaseOrderId,
            @PathVariable("saudaItemId") Long saudaItemId,
            @RequestBody UpdateSaudaProductRequest request) throws EntityNotFoundException, ExecutionNotAllowException {
        return ResponseEntity.ok(
                GlobalResponse.of(
                        HttpStatus.OK.value(),
                        openSaudaService.updateSaudaProduct(purchaseOrderId, saudaItemId, request),
                        massagesUtil.languageProcess("global.success.message", null)
                )
        );
    }

    @TrackFeature("OPEN_SAUDA_PRODUCT_REMOVE")
    @PutMapping("/{id}/products/{saudaItemId}/remove")
    public ResponseEntity<Object> removeSaudaProduct(
            @PathVariable("id") Long purchaseOrderId,
            @PathVariable("saudaItemId") Long saudaItemId) throws EntityNotFoundException, ExecutionNotAllowException {
        return ResponseEntity.ok(
                GlobalResponse.of(
                        HttpStatus.OK.value(),
                        openSaudaService.removeSaudaProduct(purchaseOrderId, saudaItemId),
                        massagesUtil.languageProcess("global.success.message", null)
                )
        );
    }
}
