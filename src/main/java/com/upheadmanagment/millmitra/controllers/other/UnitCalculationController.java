/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.other;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.other.UnitCalculationDTO;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.other.UnitCalculationService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Provides a stateless calculation endpoint for the UI to convert between
 * bag ↔ quintal quantities and bag ↔ quintal prices without persisting anything.
 *
 * <p><b>Endpoint:</b> {@code POST /api/v1/mill-mitra/calculate/unit}
 *
 * <p><b>Request body example:</b>
 * <pre>{@code
 * {
 *   "productBagMappingId": 12,
 *   "quantityInBags": 100,
 *   "pricePerBag": 250
 * }
 * }</pre>
 *
 * <p><b>Response example (all four values filled):</b>
 * <pre>{@code
 * {
 *   "productBagMappingId": 12,
 *   "quantityInBags": 100,
 *   "quantityInQuintal": 50.00,
 *   "pricePerBag": 250,
 *   "pricePerQuintal": 500.00,
 *   "bagWeight": 50,
 *   "noPerUnit": 1
 * }
 * }</pre>
 */
@RestController
@RequestMapping(BaseController.BASE_URL + "/calculate")
@RequiredArgsConstructor
public class UnitCalculationController implements BaseController {

    private final UnitCalculationService unitCalculationService;
    private final MassagesUtil massagesUtil;

    /**
     * Calculates missing bag / quintal quantity and price values from the given inputs.
     *
     * <p>At least one of {@code quantityInBags} / {@code quantityInQuintal} and/or
     * {@code pricePerBag} / {@code pricePerQuintal} should be provided.
     * The server fills in the missing counterpart using {@code SalesSaudaHelper} formulas.
     *
     * @param dto request containing {@code productBagMappingId} + known values
     * @return fully-populated calculation result
     */
    @PostMapping("/unit") // TODO : ADMIN USE // TODO: APP USE
    public ResponseEntity<Object> calculate(@RequestBody UnitCalculationDTO dto)
            throws InvalidArgumentException, EntityNotFoundException {
        return ResponseEntity.ok(
                GlobalResponse.of(
                        HttpStatus.OK.value(),
                        unitCalculationService.calculate(dto),
                        massagesUtil.languageProcess("global.success.message", null)
                )
        );
    }
}

