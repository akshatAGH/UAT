/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.tally;

import com.upheadmanagment.millmitra.dto.request_response.tally.TallyVoucherSyncRequest;
import com.upheadmanagment.millmitra.entity.tally.TallyVoucherSync;
import com.upheadmanagment.millmitra.entity.tally.TallyVoucherSyncItem;
import com.upheadmanagment.millmitra.repository.tally.TallyVoucherSyncRepo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Service class dedicated to Tally Voucher Sync operations.
 * Handles saving voucher sync payloads received from the external Tally integration.
 *
 * @author SUNIT MAL
 * @since 24-02-26
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TallyVoucherSyncService {

    private final TallyVoucherSyncRepo tallyVoucherSyncRepo;

    /**
     * Saves a Tally Voucher Sync record along with its voucher line items.
     *
     * @param request the incoming sync payload
     * @return the persisted {@link TallyVoucherSync} entity
     */
    @Transactional
    public TallyVoucherSync saveVoucherSync(TallyVoucherSyncRequest request) {
        log.info("Received TallyVoucherSync for company: {} | from: {} to: {}",
                request.getCompanyName(), request.getFromDate(), request.getToDate());

        TallyVoucherSync sync = TallyVoucherSync.builder()
                .companyName(request.getCompanyName())
                .fromDate(request.getFromDate())
                .toDate(request.getToDate())
                .build();

        if (request.getVouchers() != null && !request.getVouchers().isEmpty()) {
            List<TallyVoucherSyncItem> items = request.getVouchers().stream()
                    .map(v -> TallyVoucherSyncItem.builder()
                            .tallyVoucherSync(sync)
                            .voucherType(v.getVoucherType())
                            .voucherNumber(v.getVoucherNumber())
                            .voucherDate(v.getVoucherDate())
                            .ledgerName(v.getLedgerName())
                            .amount(v.getAmount())
                            .build())
                    .collect(Collectors.toList());
            sync.setVouchers(items);
        }

        TallyVoucherSync saved = tallyVoucherSyncRepo.save(sync);
        log.info("TallyVoucherSync saved with id: {} | vouchers count: {}",
                saved.getId(), saved.getVouchers().size());
        return saved;
    }
}

