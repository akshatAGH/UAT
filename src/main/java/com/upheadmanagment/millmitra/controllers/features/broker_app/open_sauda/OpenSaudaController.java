/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.features.broker_app.open_sauda;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.features.broker_app.request.open_sauda.OpenSaudaRequest;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.dispatch.DispatchDeliveryDTO;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.features.broker_app.open_sauda.OpenSaudaService;
import com.upheadmanagment.millmitra.telemetry.annotation.TrackFeature;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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
}
