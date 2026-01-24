/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.features.broker_app.open_sauda;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.features.broker_app.request.open_sauda.OpenSaudaRequest;
import com.upheadmanagment.millmitra.dto.request_response.dispatch.DispatchDeliveryDTO;
import com.upheadmanagment.millmitra.dto.request_response.sauda.sales.PurchaseOrderInformationDTO;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.features.broker_app.open_sauda.OpenSaudaService;
import lombok.RequiredArgsConstructor;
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

    @PostMapping("/standard-loan")
    public ResponseEntity<PurchaseOrderInformationDTO> standardLoanSauda(@RequestBody OpenSaudaRequest openSaudaRequest) {
        return ResponseEntity.ok(openSaudaService.standardLoanSauda(openSaudaRequest));
    }

    @PostMapping("/dispatch")
    public ResponseEntity<DispatchDeliveryDTO> dispatch(@RequestBody DispatchDeliveryDTO dispatchDeliveryDTO) throws AppException, InvalidArgumentException {
        return ResponseEntity.ok(openSaudaService.dispatch(dispatchDeliveryDTO));
    }
}
