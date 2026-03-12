/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.tally;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * DTO for the Tally Voucher Sync request payload.
 * Maps to POST /api/tally/voucher-sync
 *
 * @author SUNIT MAL
 * @since 24-02-26
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class TallyVoucherSyncRequest {

    private String companyName;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate fromDate;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate toDate;

    private List<VoucherItem> vouchers;

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class VoucherItem {

        private String voucherType;
        private String voucherNumber;

        @JsonFormat(pattern = "yyyy-MM-dd")
        private LocalDate voucherDate;

        private String ledgerName;
        private BigDecimal amount;
    }
}

