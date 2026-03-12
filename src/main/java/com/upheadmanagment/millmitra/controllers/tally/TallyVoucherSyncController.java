/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.tally;

import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.tally.TallyVoucherSyncRequest;
import com.upheadmanagment.millmitra.service.tally.TallyVoucherSyncService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controller for Tally Voucher Sync operations.
 * Exposes a public (no-auth) endpoint to receive and persist
 * voucher sync payloads from the external Tally integration.
 *
 * @author SUNIT MAL
 * @since 24-02-26
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/tally")
public class TallyVoucherSyncController {

    private final TallyVoucherSyncService tallyVoucherSyncService;

    /**
     * Receives a Tally voucher sync payload and persists it to the database.
     * This endpoint requires no authentication.
     *
     * @param request the voucher sync payload
     * @return GlobalResponse with the persisted record
     * @apiNote {@code POST /api/tally/voucher-sync}
     */
    @PostMapping("/voucher-sync")
    public GlobalResponse<Object> voucherSync(@RequestBody TallyVoucherSyncRequest request) {
        return GlobalResponse.of(200, tallyVoucherSyncService.saveVoucherSync(request), "Tally Voucher sync saved successfully");
    }
}

