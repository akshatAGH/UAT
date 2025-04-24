/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers;

import com.upheadmanagment.millmitra.dto.GlobalResponse;
import com.upheadmanagment.millmitra.dto.TallyPurchaseVoucher;
import com.upheadmanagment.millmitra.service.TallyService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;


/**
 * Controller class for Tally operations.
 * This class handles HTTP requests related to Tally software.
 * It is responsible for defining endpoints and processing requests.
 */
@RestController
@Slf4j
@RequestMapping("/api/v1/tally")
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
    public GlobalResponse<Object> purchaseVoucherUp(List<TallyPurchaseVoucher> vouchers) {
        return GlobalResponse.of(200, tallyService.tallyPurchaseVoucherUp(vouchers), "Tally Voucher up successfully");
    }
}
